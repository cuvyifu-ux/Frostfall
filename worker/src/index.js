/**
 * 霜落反馈接收端（Cloudflare Worker）
 *
 * 客户端只请求这里，不暴露任何收件地址；反馈与截图保存在 Workers KV。
 * 维护者通过带 token 的 /admin 页面查看，不经过任何第三方表单或邮件服务。
 *
 * 需要的绑定：
 *   KV 命名空间 FEEDBACK  -> 变量名 FEEDBACK
 * 需要的密钥：
 *   ADMIN_TOKEN            -> 管理页访问口令（长随机串）
 */

const MAX_IMAGES = 6;
const MAX_IMAGE_BYTES = 4 * 1024 * 1024;
const MAX_TOTAL_BYTES = 12 * 1024 * 1024;
const MAX_MESSAGE = 8000;
const ADMIN_PAGE_SIZE = 50;
const RETENTION_DAYS = 180;

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (url.pathname === '/health') {
      return json({ ok: true, service: 'frostfall-feedback' });
    }

    if (url.pathname === '/api/feedback') {
      if (request.method === 'OPTIONS') return cors(new Response(null, { status: 204 }));
      if (request.method !== 'POST') return json({ ok: false, error: 'method_not_allowed' }, 405);
      return handleSubmit(request, env);
    }

    if (url.pathname === '/admin' || url.pathname === '/admin/image') {
      return handleAdmin(request, env, url);
    }

    return json({ ok: false, error: 'not_found' }, 404);
  },
};

async function handleSubmit(request, env) {
  if (!env.FEEDBACK) return json({ ok: false, error: 'kv_not_bound' }, 500);

  const contentType = request.headers.get('content-type') || '';
  let message = '';
  let contact = '';
  let feedbackId = '';
  let version = '';
  let system = '';
  const images = [];

  try {
    if (contentType.includes('multipart/form-data')) {
      const form = await request.formData();
      message = String(form.get('message') || '');
      contact = String(form.get('contact') || '');
      feedbackId = String(form.get('feedback_id') || '');
      version = String(form.get('version') || '');
      system = String(form.get('system') || '');
      for (const [key, value] of form.entries()) {
        if (key !== 'attachments[]' && key !== 'attachments') continue;
        if (typeof value === 'string') continue;
        if (images.length >= MAX_IMAGES) break;
        if (value.size > MAX_IMAGE_BYTES) continue;
        const buffer = new Uint8Array(await value.arrayBuffer());
        images.push({
          name: sanitizeName(value.name || `image-${images.length}.jpg`),
          type: value.type || 'image/jpeg',
          size: buffer.byteLength,
          data: base64(buffer),
        });
      }
    } else if (contentType.includes('application/json')) {
      const body = await request.json();
      message = String(body.message || '');
      contact = String(body.contact || '');
      feedbackId = String(body.feedback_id || '');
      version = String(body.version || '');
      system = String(body.system || '');
      for (const image of body.images || []) {
        if (images.length >= MAX_IMAGES) break;
        const raw = String(image.data || '');
        if (!raw) continue;
        const bytes = raw.length * 0.75;
        if (bytes > MAX_IMAGE_BYTES) continue;
        images.push({
          name: sanitizeName(image.name || `image-${images.length}.jpg`),
          type: String(image.type || 'image/jpeg'),
          size: Math.round(bytes),
          data: raw,
        });
      }
    } else {
      return json({ ok: false, error: 'unsupported_content_type' }, 415);
    }
  } catch (e) {
    return json({ ok: false, error: 'bad_request' }, 400);
  }

  const trimmed = message.trim();
  if (trimmed.length < 5) return json({ ok: false, error: 'message_too_short' }, 400);
  if (trimmed.length > MAX_MESSAGE) return json({ ok: false, error: 'message_too_long' }, 413);

  const totalBytes = images.reduce((sum, image) => sum + image.size, 0);
  if (totalBytes > MAX_TOTAL_BYTES) return json({ ok: false, error: 'attachments_too_large' }, 413);

  const now = Date.now();
  const id = `${now.toString(36)}-${randomId(6)}`;
  const record = {
    id,
    receivedAt: new Date(now).toISOString(),
    message: trimmed,
    contact: contact.slice(0, 200),
    feedbackId: feedbackId.slice(0, 64),
    version: version.slice(0, 40),
    system: system.slice(0, 160),
    clientIp: request.headers.get('cf-connecting-ip') || '',
    images,
  };

  // 键名把时间戳倒序编码，list 时自然按新到旧排列。
  const key = `fb/${(9999999999999 - now).toString().padStart(13, '0')}-${id}`;
  await env.FEEDBACK.put(key, JSON.stringify(record), {
    expirationTtl: RETENTION_DAYS * 24 * 60 * 60,
  });

  return json({ ok: true, id });
}

async function handleAdmin(request, env, url) {
  const token = url.searchParams.get('token') || '';
  const expected = env.ADMIN_TOKEN || '';
  if (!expected || token !== expected) {
    return new Response('未授权：请在 URL 上带 ?token=<ADMIN_TOKEN>', {
      status: 401,
      headers: { 'content-type': 'text/plain; charset=utf-8' },
    });
  }
  if (!env.FEEDBACK) return new Response('KV 未绑定', { status: 500 });

  if (url.pathname === '/admin/image') {
    const id = url.searchParams.get('id') || '';
    const index = Number(url.searchParams.get('i') || '0');
    const key = await findKeyById(env, id);
    if (!key) return new Response('记录不存在', { status: 404 });
    const raw = await env.FEEDBACK.get(key);
    if (!raw) return new Response('记录不存在', { status: 404 });
    const record = JSON.parse(raw);
    const image = record.images?.[index];
    if (!image) return new Response('图片不存在', { status: 404 });
    return new Response(unbase64(image.data), {
      headers: {
        'content-type': image.type,
        'cache-control': 'private, max-age=3600',
      },
    });
  }

  const list = await env.FEEDBACK.list({ prefix: 'fb/', limit: ADMIN_PAGE_SIZE });
  const keys = list.keys.map((entry) => entry.name);
  const records = [];
  for (const key of keys) {
    const raw = await env.FEEDBACK.get(key);
    if (!raw) continue;
    const record = JSON.parse(raw);
    records.push({
      id: record.id,
      receivedAt: record.receivedAt,
      message: record.message,
      contact: record.contact,
      feedbackId: record.feedbackId,
      version: record.version,
      system: record.system,
      imageCount: record.images?.length || 0,
    });
  }

  const rows = records.map((record) => `
    <article>
      <header>
        <strong>${escapeHtml(record.receivedAt)}</strong>
        <span>${escapeHtml(record.version || '未知版本')} · ${escapeHtml(record.system || '')}</span>
      </header>
      <pre>${escapeHtml(record.message)}</pre>
      ${record.contact ? `<p class="contact">联系方式：${escapeHtml(record.contact)}</p>` : ''}
      <p class="meta">编号：${escapeHtml(record.feedbackId || record.id)}</p>
      ${record.imageCount ? `<div class="thumbs">${Array.from({ length: record.imageCount }, (_, i) =>
        `<a href="/admin/image?id=${encodeURIComponent(record.id)}&i=${i}&token=${encodeURIComponent(token)}" target="_blank"><img src="/admin/image?id=${encodeURIComponent(record.id)}&i=${i}&token=${encodeURIComponent(token)}" alt="截图"></a>`,
      ).join('')}</div>` : ''}
    </article>`).join('');

  const html = `<!doctype html><html lang="zh-CN"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>霜落反馈</title>
<style>
body{font-family:system-ui,-apple-system,"Segoe UI",sans-serif;background:#111318;color:#e8eaef;margin:0;padding:16px}
h1{font-size:18px;margin:0 0 4px}
.tip{color:#8d95a5;font-size:12px;margin-bottom:16px}
article{background:#1a1d24;border-radius:14px;padding:14px;margin-bottom:12px}
header{display:flex;justify-content:space-between;gap:8px;font-size:12px;color:#8d95a5;margin-bottom:8px}
pre{white-space:pre-wrap;word-break:break-word;font-family:inherit;font-size:13px;line-height:1.6;margin:0 0 8px}
.contact,.meta{font-size:12px;color:#8d95a5;margin:0 0 6px}
.thumbs{display:flex;gap:8px;flex-wrap:wrap;margin-top:8px}
.thumbs img{width:96px;height:96px;object-fit:cover;border-radius:10px;background:#000}
</style></head><body>
<h1>霜落反馈</h1>
<p class="tip">最近 ${records.length} 条 · 保存 ${RETENTION_DAYS} 天</p>
${rows || '<p class="tip">还没有反馈。</p>'}
</body></html>`;

  return new Response(html, { headers: { 'content-type': 'text/html; charset=utf-8' } });
}

async function findKeyById(env, id) {
  const list = await env.FEEDBACK.list({ prefix: 'fb/', limit: 200 });
  return list.keys.map((entry) => entry.name).find((name) => name.endsWith(`-${id}`)) || null;
}

function json(payload, status = 200) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: { 'content-type': 'application/json; charset=utf-8' },
  });
}

function cors(response) {
  response.headers.set('access-control-allow-origin', '*');
  response.headers.set('access-control-allow-headers', 'content-type');
  response.headers.set('access-control-allow-methods', 'POST, OPTIONS');
  return response;
}

function sanitizeName(name) {
  return name.replace(/[^A-Za-z0-9._-]/g, '_').slice(0, 80) || 'image.jpg';
}

function randomId(length) {
  const alphabet = 'abcdefghijkmnpqrstuvwxyz23456789';
  const bytes = crypto.getRandomValues(new Uint8Array(length));
  return Array.from(bytes, (byte) => alphabet[byte % alphabet.length]).join('');
}

function base64(bytes) {
  let binary = '';
  const chunk = 0x8000;
  for (let i = 0; i < bytes.length; i += chunk) {
    binary += String.fromCharCode(...bytes.subarray(i, i + chunk));
  }
  return btoa(binary);
}

function unbase64(text) {
  const binary = atob(text);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i += 1) bytes[i] = binary.charCodeAt(i);
  return bytes;
}

function escapeHtml(text) {
  return String(text)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}
