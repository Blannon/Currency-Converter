/* MonitoRate Studio: the site's own private editor. No libraries, no outside services. */
(() => {
  'use strict';
  const cfg = JSON.parse(document.getElementById('studio-config').textContent);
  const app = document.getElementById('app');
  const BASE = cfg.base;                    // e.g. /Currency-Converter/
  const IMG = BASE + 'blog/images/';
  const SECTIONS = [['guides', 'Guide'], ['news', 'Money news'], ['scams', 'Scam alert']];
  const SECTION_LABEL = Object.fromEntries(SECTIONS);
  const LANG_LABEL = Object.fromEntries(cfg.languages.map(l => [l.id, l.label]));

  // ---------------------------------------------------------------- helpers

  /** Builds DOM nodes. Text is always set as text, never parsed as HTML. */
  function h(tag, attrs, ...kids) {
    const el = document.createElement(tag);
    for (const [k, v] of Object.entries(attrs || {})) {
      if (v == null || v === false) continue;
      if (k.startsWith('on')) el.addEventListener(k.slice(2), v);
      else if (k === 'class') el.className = v;
      else if (k === 'value') el.value = v;
      else el.setAttribute(k, v === true ? '' : v);
    }
    for (const kid of kids.flat()) if (kid != null && kid !== false) el.append(kid.nodeType ? kid : String(kid));
    return el;
  }

  const ICONS = {
    bold: 'M7 5h6a3.5 3.5 0 0 1 0 7H7zM7 12h7a3.5 3.5 0 0 1 0 7H7z',
    italic: 'M14 5h-4M14 19h-4M14.5 5l-5 14',
    link: 'M10 14a4 4 0 0 0 5.66 0l3-3a4 4 0 0 0-5.66-5.66l-1 1M14 10a4 4 0 0 0-5.66 0l-3 3a4 4 0 0 0 5.66 5.66l1-1',
    quote: 'M7 11H4V7h4v4l-2 5M17 11h-3V7h4v4l-2 5',
    ul: 'M9 6h11M9 12h11M9 18h11M4.5 6h.01M4.5 12h.01M4.5 18h.01',
    ol: 'M10 6h10M10 12h10M10 18h10M4 5l1-1v4M4 12h2l-2 2h2M4 17h2v3H4',
    image: 'M4 5h16v14H4zM4 15l4-4 4 4 3-3 5 5M15.5 9.5h.01',
    hr: 'M4 12h16',
    code: 'M9 8l-4 4 4 4M15 8l4 4-4 4',
    undo: 'M9 14L4 9l5-5M4 9h10a6 6 0 0 1 0 12h-3',
    redo: 'M15 14l5-5-5-5M20 9H10a6 6 0 0 0 0 12h3',
    gear: 'M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 0 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 0 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 0 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 0 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z',
    eye: 'M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12zM12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z',
    back: 'M15 18l-6-6 6-6',
    more: 'M5 12h.01M12 12h.01M19 12h.01',
  };
  function icon(name) {
    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('viewBox', '0 0 24 24');
    svg.setAttribute('fill', 'none');
    svg.setAttribute('stroke', 'currentColor');
    svg.setAttribute('stroke-width', '2');
    svg.setAttribute('stroke-linecap', 'round');
    svg.setAttribute('stroke-linejoin', 'round');
    svg.setAttribute('aria-hidden', 'true');
    const p = document.createElementNS('http://www.w3.org/2000/svg', 'path');
    p.setAttribute('d', ICONS[name]);
    svg.append(p);
    return svg;
  }

  let toastTimer;
  function toast(msg, bad) {
    const t = document.getElementById('toast');
    t.textContent = msg;
    t.className = 'show' + (bad ? ' bad' : '');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { t.className = ''; }, bad ? 7000 : 3800);
  }

  async function api(method, path, body, isForm) {
    const opts = { method, headers: { 'X-CSRF-Token': cfg.csrf }, credentials: 'same-origin' };
    if (body !== undefined) {
      if (isForm) opts.body = body;
      else { opts.body = JSON.stringify(body); opts.headers['Content-Type'] = 'application/json'; }
    }
    const res = await fetch(BASE + 'admin/api/' + path, opts);
    let data = null;
    try { data = await res.json(); } catch (_) { /* empty */ }
    if (res.status === 401) { toast('Your session ended. Reload the page to sign in again.', true); throw new Error('signed out'); }
    if (!res.ok) throw new Error((data && data.message) || 'Something went wrong (' + res.status + ').');
    return data;
  }

  function confirmBox(title, text, okLabel, danger) {
    return new Promise(resolve => {
      const close = v => { box.remove(); resolve(v); };
      const box = h('div', { class: 'confirm', onclick: e => { if (e.target === box) close(false); } },
        h('div', { role: 'dialog', 'aria-modal': 'true', 'aria-label': title },
          h('h2', null, title), h('p', { class: 'muted' }, text),
          h('div', { class: 'acts' },
            h('button', { class: 'btn', onclick: () => close(false) }, 'Cancel'),
            h('button', { class: 'btn ' + (danger ? 'danger' : 'primary'), onclick: () => close(true) }, okLabel))));
      document.body.append(box);
      box.querySelector('.acts .btn:last-child').focus();
    });
  }

  /** A small floating text box next to the selection, used for links and image descriptions. */
  function ask(placeholder, value, anchorRect) {
    return new Promise(resolve => {
      document.querySelectorAll('.linkbox').forEach(b => b.remove());
      const input = h('input', { type: 'text', placeholder, value: value || '' });
      const done = v => { box.remove(); resolve(v); };
      const box = h('div', { class: 'linkbox' }, input,
        h('button', { class: 'btn primary', onclick: () => done(input.value.trim()) }, 'OK'),
        h('button', { class: 'btn ghost', onclick: () => done(null) }, 'Cancel'));
      input.addEventListener('keydown', e => {
        if (e.key === 'Enter') { e.preventDefault(); done(input.value.trim()); }
        if (e.key === 'Escape') { e.preventDefault(); done(null); }
      });
      const r = anchorRect || { left: innerWidth / 2 - 180, bottom: innerHeight / 3 };
      box.style.left = Math.max(8, Math.min(r.left + scrollX, innerWidth - 420)) + 'px';
      box.style.top = (r.bottom + scrollY + 8) + 'px';
      document.body.append(box);
      input.focus();
      input.select();
    });
  }

  const fmtDate = s => {
    if (!s) return '';
    const d = new Date(s.length <= 10 ? s + 'T00:00:00Z' : s);
    return isNaN(d) ? s : d.toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric', timeZone: s.length <= 10 ? 'UTC' : undefined });
  };
  const todayUtc = () => new Date().toISOString().slice(0, 10);
  const slugify = s => s.toLowerCase().normalize('NFKD').replace(/[\u0300-\u036f]/g, '').replace(/[^a-z0-9]+/g, '-').replace(/^-+|-+$/g, '').slice(0, 80).replace(/-+$/, '');
  const words = text => (text.match(/\S+/g) || []).length;

  // ---------------------------------------------------------------- routing

  let leaveGuard = null;   // returns true when it's fine to leave the current screen
  let current = location.hash;
  window.addEventListener('hashchange', () => {
    if (leaveGuard && !leaveGuard()) { history.replaceState(null, '', current); return; }
    route();
  });
  window.addEventListener('beforeunload', e => { if (leaveGuard && !leaveGuard(true)) { e.preventDefault(); e.returnValue = ''; } });

  function route() {
    current = location.hash;
    leaveGuard = null;
    document.querySelectorAll('.linkbox,.scrim,.confirm').forEach(n => n.remove());
    const m = location.hash.match(/^#\/edit\/([a-z]{2})\/([a-z0-9-]+\.md)$/);
    if (m) return editor(m[1], m[2]);
    const n = location.hash.match(/^#\/new(?:\/([a-z]{2}))?$/);
    if (n) return editor(n[1] || 'en', null);
    return dashboard();
  }

  // ---------------------------------------------------------------- dashboard

  const dashState = { tab: 'all', lang: 'all', q: '' };

  async function dashboard() {
    document.title = 'Posts · MonitoRate Studio';
    app.replaceChildren(h('div', { class: 'dash' }, sidebar(), h('main', { class: 'main' }, h('p', { class: 'muted' }, 'Loading your posts…'))));
    let posts;
    try { posts = await api('GET', 'posts'); } catch (e) { toast(e.message, true); return; }
    renderDash(posts);
  }

  function sidebar(posts) {
    const count = s => posts ? posts.filter(p => s === 'all' || p.status === s).length : '';
    const nav = (id, label) => h('button', {
      class: 'nav' + (dashState.tab === id ? ' on' : ''),
      onclick: () => { dashState.tab = id; renderDash(posts); },
    }, label, h('span', { class: 'n' }, count(id)));
    const logout = h('form', { method: 'post', action: BASE + 'admin/logout' },
      h('input', { type: 'hidden', name: 'csrf', value: cfg.csrf }),
      h('button', { class: 'nav', type: 'submit' }, 'Sign out'));
    return h('aside', { class: 'side' },
      h('div', { class: 'brand' }, h('span', { class: 'mark', 'aria-hidden': 'true' }), 'MonitoRate ', h('b', null, 'Studio')),
      h('a', { class: 'btn primary', href: '#/new' }, 'New post'),
      nav('all', 'All posts'), nav('draft', 'Drafts'), nav('scheduled', 'Scheduled'), nav('published', 'Published'),
      h('div', { class: 'foot' },
        h('a', { class: 'nav', href: BASE + 'blog/', target: '_blank', rel: 'noopener' }, 'View the blog ↗'),
        logout));
  }

  function renderDash(posts) {
    const langs = [...new Set(posts.map(p => p.lang))];
    const titles = { all: 'Posts', draft: 'Drafts', scheduled: 'Scheduled', published: 'Published' };
    const search = h('input', { class: 'search', type: 'search', placeholder: 'Search posts', value: dashState.q, 'aria-label': 'Search posts' });
    search.addEventListener('input', () => { dashState.q = search.value; renderList(); });
    const list = h('ul', { class: 'rows' });
    function renderList() {
      const ql = dashState.q.toLowerCase();
      const rows = posts.filter(p =>
        (dashState.tab === 'all' || p.status === dashState.tab) &&
        (dashState.lang === 'all' || p.lang === dashState.lang) &&
        (!ql || (p.title + ' ' + p.description).toLowerCase().includes(ql)));
      list.replaceChildren(...(rows.length ? rows.map(row) : [emptyState()]));
    }
    const langSel = langs.length > 1 ? h('select', {
      'aria-label': 'Language', onchange: e => { dashState.lang = e.target.value; renderList(); },
    }, h('option', { value: 'all' }, 'All languages'), ...langs.map(l => h('option', { value: l, selected: dashState.lang === l }, LANG_LABEL[l] || l))) : null;
    const newLang = h('select', { 'aria-label': 'New post language', onchange: e => { if (e.target.value) location.hash = '#/new/' + e.target.value; } },
      h('option', { value: '' }, 'New translation…'), ...cfg.languages.filter(l => l.id !== 'en').map(l => h('option', { value: l.id }, l.label)));
    app.replaceChildren(h('div', { class: 'dash' }, sidebar(posts), h('main', { class: 'main' },
      h('h1', null, titles[dashState.tab]),
      h('div', { class: 'bar' }, search, langSel, newLang),
      list)));
    renderList();
  }

  function emptyState() {
    const msg = { draft: 'No drafts', scheduled: 'Nothing scheduled', published: 'Nothing published yet', all: 'No posts yet' }[dashState.tab];
    return h('li', { class: 'empty' }, h('h2', null, dashState.q ? 'No posts match your search' : msg),
      h('p', null, 'Start writing and your post saves itself as a draft.'), h('a', { class: 'btn primary', href: '#/new' }, 'New post'));
  }

  function row(p) {
    const cover = p.cover ? (p.cover.startsWith('http') ? p.cover : IMG + p.cover.replace(/^.*images\//, '')) : null;
    const when = p.status === 'draft' ? 'Edited ' + new Date(p.modified).toLocaleDateString(undefined, { day: 'numeric', month: 'short' })
      : (p.status === 'scheduled' ? 'Goes live ' : '') + fmtDate(p.date);
    const open = () => { location.hash = '#/edit/' + p.lang + '/' + p.file; };
    return h('li', { class: 'row', tabindex: '0', onclick: open, onkeydown: e => { if (e.key === 'Enter') open(); } },
      h('div', null,
        h('p', { class: 't' }, p.title || 'Untitled'),
        p.description ? h('p', { class: 'd' }, p.description) : null,
        h('div', { class: 'm' },
          h('span', { class: 'pill ' + p.status }, p.status),
          h('span', null, when),
          h('span', null, SECTION_LABEL[p.section] || p.section),
          p.lang !== 'en' ? h('span', null, LANG_LABEL[p.lang] || p.lang) : null,
          h('span', null, p.words.toLocaleString() + ' words'),
          p.status === 'published' ? h('a', { href: BASE + p.path, target: '_blank', rel: 'noopener', onclick: e => e.stopPropagation() }, 'View ↗') : null)),
      cover ? h('img', { src: cover, alt: '', loading: 'lazy' }) : h('div', { class: 'ph' }));
  }

  // ---------------------------------------------------------------- Markdown <-> editor HTML

  const BLOCKS = new Set(['P', 'DIV', 'H1', 'H2', 'H3', 'H4', 'H5', 'H6', 'BLOCKQUOTE', 'UL', 'OL', 'HR', 'PRE', 'TABLE', 'FIGURE']);

  function toSrc(src) {           // editor image address -> address in the Markdown file
    const s = src || '';
    const abs = location.origin + IMG;
    if (s.startsWith(abs)) return 'images/' + s.slice(abs.length);
    if (s.startsWith(IMG)) return 'images/' + s.slice(IMG.length);
    return s;
  }
  function fromSrc(src) {         // Markdown image address -> address the editor can show
    const s = src || '';
    if (/^(https?:|data:|blob:)/.test(s) || s.startsWith('/')) return s;
    return IMG + s.replace(/^.*images\//, '');
  }
  function toHref(href) {
    const s = href || '';
    const abs = location.origin + BASE;
    if (s.startsWith(abs)) return '/' + s.slice(abs.length);
    if (s.startsWith(BASE)) return '/' + s.slice(BASE.length);
    return s;
  }
  const escMd = t => t.replace(/\\/g, '\\\\').replace(/([*_`[\]<])/g, '\\$1');

  function inline(node) {
    let out = '';
    for (const n of node.childNodes) {
      if (n.nodeType === 3) { out += escMd(n.nodeValue.replace(/\s+/g, ' ')); continue; }
      if (n.nodeType !== 1) continue;
      const tag = n.tagName;
      const wrap = (mark) => {
        const inner = inline(n);
        if (!inner.trim()) return inner;
        const lead = inner.match(/^\s*/)[0], trail = inner.match(/\s*$/)[0];
        return lead + mark + inner.trim() + mark + trail;
      };
      if (tag === 'STRONG' || tag === 'B') out += wrap('**');
      else if (tag === 'EM' || tag === 'I') out += wrap('*');
      else if (tag === 'CODE') out += '`' + n.textContent.replace(/`/g, '') + '`';
      else if (tag === 'BR') out += '\\\n';
      else if (tag === 'A') {
        const text = inline(n).trim();
        const href = toHref(n.getAttribute('href'));
        out += href ? '[' + (text || href) + '](' + href.replace(/[()\s]/g, encodeURIComponent) + ')' : text;
      } else if (tag === 'IMG') out += '![' + (n.getAttribute('alt') || '').replace(/[[\]]/g, '') + '](' + toSrc(n.getAttribute('src')) + ')';
      else if (BLOCKS.has(tag)) out += ' ' + inline(n) + ' ';
      else out += inline(n);
    }
    return out;
  }

  function blocks(node, depth) {
    const out = [];
    let loose = null;                 // stray inline content collected into a paragraph
    const flush = () => { if (loose) { const t = inline(loose).trim(); if (t) out.push(t); loose = null; } };
    for (const n of node.childNodes) {
      if (n.nodeType === 1 && BLOCKS.has(n.tagName)) { flush(); const b = block(n, depth); if (b) out.push(b); continue; }
      if (n.nodeType === 3 && !n.nodeValue.trim() && !loose) continue;
      if (n.nodeType === 1 && n.tagName === 'IMG') { flush(); out.push(inline(h('span', null, n.cloneNode()))); continue; }
      loose = loose || document.createElement('span');
      loose.append(n.cloneNode(true));
    }
    flush();
    return out.join('\n\n');
  }

  function list(n, depth) {
    let i = 1;
    return [...n.children].filter(li => li.tagName === 'LI').map(li => {
      const marker = n.tagName === 'OL' ? (i++) + '. ' : '- ';
      const pad = ' '.repeat(marker.length);
      const parts = [];
      let text = h('span');
      for (const c of li.childNodes) {
        if (c.nodeType === 1 && (c.tagName === 'UL' || c.tagName === 'OL')) {
          parts.push(inline(text).trim()); text = h('span');
          parts.push(list(c, depth + 1).split('\n').map(l => pad + l).join('\n'));
        } else if (c.nodeType === 1 && c.tagName === 'P') {
          text.append(...[...c.childNodes].map(x => x.cloneNode(true)), ' ');
        } else text.append(c.cloneNode(true));
      }
      parts.unshift(inline(text).trim());
      return marker + parts.filter(Boolean).join('\n');
    }).join('\n');
  }

  function block(n, depth) {
    const tag = n.tagName;
    if (tag === 'P' || tag === 'DIV' || tag === 'FIGURE') {
      // Browsers sometimes nest lists or quotes inside a paragraph while editing; treat those as blocks.
      const nested = [...n.children].some(c => BLOCKS.has(c.tagName));
      return tag !== 'P' || nested ? blocks(n, depth) : inline(n).trim();
    }
    if (/^H[1-6]$/.test(tag)) {
      const level = Math.min(4, Math.max(2, +tag[1]));
      const t = inline(n).trim();
      return t ? '#'.repeat(level) + ' ' + t : '';
    }
    if (tag === 'BLOCKQUOTE') return blocks(n, depth).split('\n').map(l => l ? '> ' + l : '>').join('\n');
    if (tag === 'UL' || tag === 'OL') return list(n, depth);
    if (tag === 'HR') return '---';
    if (tag === 'PRE') return '```\n' + n.textContent.replace(/\n$/, '') + '\n```';
    if (tag === 'TABLE') {
      const rows = [...n.querySelectorAll('tr')].map(tr => [...tr.children].map(c => inline(c).trim().replace(/\|/g, '\\|')));
      if (!rows.length) return '';
      const width = Math.max(...rows.map(r => r.length));
      const line = r => '| ' + Array.from({ length: width }, (_, i) => r[i] || '').join(' | ') + ' |';
      return [line(rows[0]), '|' + Array(width).fill('---').join('|') + '|', ...rows.slice(1).map(line)].join('\n');
    }
    return inline(n).trim();
  }

  const toMarkdown = el => blocks(el, 0).replace(/\n{3,}/g, '\n\n').trim() + '\n';

  /** Keeps only the formatting a post can have, so pasted pages and documents arrive clean. */
  const ALLOWED = {
    P: [], H2: [], H3: [], H4: [], BLOCKQUOTE: [], UL: [], OL: [], LI: [], STRONG: [], B: [], EM: [], I: [], A: ['href'],
    IMG: ['src', 'alt'], HR: [], BR: [], CODE: [], PRE: [], TABLE: [], THEAD: [], TBODY: [], TR: [], TH: [], TD: [],
  };
  const RENAME = { H1: 'H2', H5: 'H4', H6: 'H4', DIV: 'P', SECTION: 'P', ARTICLE: 'P' };
  function clean(src, dest) {
    for (const n of [...src.childNodes]) {
      if (n.nodeType === 3) { dest.append(n.nodeValue); continue; }
      if (n.nodeType !== 1) continue;
      if (/^(SCRIPT|STYLE|TEMPLATE|IFRAME|OBJECT|EMBED|META|LINK|TITLE|NOSCRIPT|SVG|BUTTON|INPUT|SELECT|TEXTAREA|FORM)$/.test(n.tagName)) continue;
      const tag = RENAME[n.tagName] || n.tagName;
      if (!ALLOWED[tag]) { clean(n, dest); continue; }
      // Google Docs wraps everything in <b style="font-weight:normal">; don't make it bold.
      if (tag === 'B' && /font-weight:\s*(normal|400)/.test(n.getAttribute('style') || '')) { clean(n, dest); continue; }
      const el = document.createElement(tag);
      for (const a of ALLOWED[tag]) {
        let v = n.getAttribute(a);
        if (v == null) continue;
        if (a === 'href' && !/^(https?:|mailto:|\/|#)/i.test(v.trim())) continue;
        if (a === 'src' && !/^(https?:|\/|images\/)/i.test(v.trim())) continue;
        if (a === 'src') v = fromSrc(v.trim());
        el.setAttribute(a, v);
      }
      if (tag === 'A') { el.setAttribute('rel', 'noopener'); }
      clean(n, el);
      dest.append(el);
    }
    return dest;
  }
  const cleanHtml = html => clean(new DOMParser().parseFromString(html, 'text/html').body, document.createDocumentFragment());

  // ---------------------------------------------------------------- editor

  async function editor(lang, file) {
    let post, html = '';
    if (file) {
      app.replaceChildren(h('p', { class: 'muted loading' }, 'Opening…'));
      try { const r = await api('GET', 'posts/' + lang + '/' + file); post = r.post; html = r.html; } catch (e) { toast(e.message, true); location.hash = '#/'; return; }
    } else {
      post = {
        file: '', lang, slug: '', title: '', description: '', section: 'guides', topics: [], date: '', updated: '',
        author: (cfg.authors[0] && cfg.authors[0].name) || 'MonitoRate Editorial Team', cover: '', coverAlt: '', coverCredit: '',
        coverCreditUrl: '', example: '', translationOf: '', draft: true, body: '',
      };
    }
    const wasDraft = post.draft;
    let status = !file ? 'new' : post.draft ? 'draft' : (post.date.slice(0, 10) > todayUtc() ? 'scheduled' : 'published');
    let dirty = false, bodyDirty = false, saving = false, slugTouched = !!file, sourceMode = false, autosaveTimer;
    const backupKey = 'studio:' + lang + '/' + (file || 'new');

    // --- top bar
    const state = h('span', { class: 'state' });
    const primary = h('button', { class: 'btn primary' });
    // "More" menu: a button that opens a small list of actions.
    const item = (v, label) => h('button', { class: 'mi', 'data-v': v, role: 'menuitem', onclick: () => { menu.hidden = true; more(v); } }, label);
    const menu = h('div', { class: 'menu', role: 'menu', hidden: true },
      item('source', 'Edit as Markdown'), item('view', 'View on the site'), item('unpublish', 'Unpublish (back to draft)'), item('delete', 'Delete post'));
    const moreBtn = h('button', { class: 'btn ghost', 'aria-haspopup': 'menu', 'aria-label': 'More actions', onclick: e => { e.stopPropagation(); menu.hidden = !menu.hidden; } }, icon('more'));
    const moreMenu = h('div', { class: 'more' }, moreBtn, menu);
    document.addEventListener('click', e => { if (!moreMenu.contains(e.target)) menu.hidden = true; });
    const top = h('header', { class: 'top' },
      h('div', { class: 'top-in' },
        h('a', { class: 'btn ghost', href: '#/', 'aria-label': 'Back to posts' }, icon('back'), h('span', { class: 'hide-s' }, 'Posts')),
        state,
        h('button', { class: 'btn ghost', onclick: () => settings(false), title: 'Post settings' }, icon('gear'), h('span', { class: 'hide-s' }, 'Settings')),
        h('button', { class: 'btn', onclick: preview }, icon('eye'), h('span', { class: 'hide-s' }, 'Preview')),
        moreMenu, primary));

    // --- toolbar
    const styleSel = h('select', { 'aria-label': 'Text style', onchange: e => { body.focus(); restore(); exec('formatBlock', '<' + e.target.value + '>'); } },
      h('option', { value: 'p' }, 'Normal text'), h('option', { value: 'h2' }, 'Heading'), h('option', { value: 'h3' }, 'Subheading'), h('option', { value: 'h4' }, 'Small heading'));
    const tool = (name, label, fn) => h('button', { class: 'tool', type: 'button', title: label, 'aria-label': label, 'data-t': name,
      onmousedown: e => e.preventDefault(), onclick: fn }, icon(name));
    const tools = h('div', { class: 'tools', role: 'toolbar', 'aria-label': 'Formatting' },
      tool('undo', 'Undo (Ctrl+Z)', () => exec('undo')), tool('redo', 'Redo (Ctrl+Y)', () => exec('redo')), h('span', { class: 'sep' }),
      styleSel, h('span', { class: 'sep' }),
      tool('bold', 'Bold (Ctrl+B)', () => exec('bold')), tool('italic', 'Italic (Ctrl+I)', () => exec('italic')),
      tool('link', 'Link (Ctrl+K)', addLink), tool('code', 'Code', inlineCode), h('span', { class: 'sep' }),
      tool('quote', 'Quote', () => toggleBlock('blockquote')), tool('ul', 'Bulleted list', () => exec('insertUnorderedList')),
      tool('ol', 'Numbered list', () => exec('insertOrderedList')), h('span', { class: 'sep' }),
      tool('image', 'Image', () => pickImage(insertImage)), tool('hr', 'Divider', () => exec('insertHorizontalRule')));

    // --- page
    const coverBox = h('div');
    const title = h('textarea', { class: 'ttl', rows: '1', placeholder: 'Title', 'aria-label': 'Title', value: post.title });
    const sub = h('textarea', { class: 'sub', rows: '1', placeholder: 'Add a subtitle…', 'aria-label': 'Subtitle (also shown in Google)', value: post.description });
    const authorName = h('b', null, post.author);
    const byline = h('div', { class: 'byline' }, h('span', { class: 'av' }, (post.author || 'M')[0].toUpperCase()),
      h('div', null, authorName, h('div', null, LANG_LABEL[lang] + ' · ' + SECTION_LABEL[post.section])));
    const body = h('div', { class: 'body', contenteditable: 'true', role: 'textbox', 'aria-multiline': 'true', 'aria-label': 'Post', spellcheck: 'true', 'data-placeholder': 'Start writing…' });
    body.append(cleanHtml(html));
    const source = h('textarea', { class: 'source', hidden: true, 'aria-label': 'Markdown source', spellcheck: 'false' });
    const wc = h('div', { class: 'wc' });
    app.replaceChildren(top, h('div', { class: 'toolwrap' }, tools),
      h('main', { class: 'page' }, coverBox, title, sub, byline, body, source), wc);
    // Keep the formatting bar right under the top bar, whatever its height on this screen.
    const pin = () => { const w = app.querySelector('.toolwrap'); if (w) w.style.top = top.offsetHeight + 'px'; };
    pin(); window.addEventListener('resize', pin);
    try { document.execCommand('defaultParagraphSeparator', false, 'p'); document.execCommand('styleWithCSS', false, false); } catch (_) { /* old browser */ }

    const grow = t => { t.style.height = 'auto'; t.style.height = t.scrollHeight + 'px'; };
    [title, sub].forEach(t => { grow(t); t.addEventListener('input', () => grow(t)); });
    title.addEventListener('keydown', e => { if (e.key === 'Enter') { e.preventDefault(); sub.focus(); } });
    sub.addEventListener('keydown', e => { if (e.key === 'Enter') { e.preventDefault(); body.focus(); } });
    title.addEventListener('input', () => { post.title = title.value.replace(/\n/g, ' '); if (!slugTouched) post.slug = slugify(post.title); changed(); });
    sub.addEventListener('input', () => { post.description = sub.value.replace(/\n/g, ' '); changed(); });
    if (!file) setTimeout(() => title.focus(), 0);

    function drawCover() {
      if (post.cover) {
        coverBox.replaceChildren(h('div', { class: 'cover' },
          h('img', { src: fromSrc(post.cover), alt: post.coverAlt || '' }),
          h('div', { class: 'over' },
            h('button', { class: 'btn', onclick: () => pickImage(setCover) }, 'Change'),
            h('button', { class: 'btn', onclick: () => { post.cover = ''; drawCover(); changed(); } }, 'Remove'))));
      } else {
        coverBox.replaceChildren(h('div', { class: 'addcover' },
          h('button', { class: 'btn ghost', onclick: () => pickImage(setCover) }, icon('image'), 'Add cover image'),
          h('button', { class: 'btn ghost', onclick: async () => {
            const url = await ask('Paste an image address (https://…)', '');
            if (url && /^https:\/\//.test(url)) { post.cover = url; drawCover(); changed(); }
          } }, 'Use an image link')));
      }
    }
    drawCover();

    // --- editing commands
    let savedRange = null;
    const remember = () => { const s = getSelection(); if (s.rangeCount && body.contains(s.anchorNode)) savedRange = s.getRangeAt(0).cloneRange(); };
    const restore = () => { if (savedRange) { const s = getSelection(); s.removeAllRanges(); s.addRange(savedRange); } };
    document.addEventListener('selectionchange', () => { if (document.activeElement === body) { remember(); refreshTools(); } });

    function exec(cmd, arg) {
      if (sourceMode) return;
      body.focus();
      document.execCommand(cmd, false, arg);
      unnest();
      bodyChanged();
    }
    /** Chrome puts a new list or quote inside the paragraph it started in; lift it out, keeping the cursor. */
    function unnest() {
      const sel = getSelection();
      const node = sel.anchorNode, off = sel.anchorOffset;
      let moved = false;
      body.querySelectorAll(':scope > p').forEach(para => {
        if (![...para.children].some(c => BLOCKS.has(c.tagName))) return;
        const frag = document.createDocumentFragment();
        let run = null;
        for (const c of [...para.childNodes]) {
          if (c.nodeType === 1 && BLOCKS.has(c.tagName)) { run = null; frag.append(c); }
          else if (c.nodeType === 3 && !c.nodeValue.trim() && !run) continue;
          else if (c.nodeType === 1 && c.tagName === 'BR' && !run) continue;
          else { if (!run) { run = document.createElement('p'); frag.append(run); } run.append(c); }
        }
        para.replaceWith(frag);
        moved = true;
      });
      if (moved && node && body.contains(node)) {
        const r = document.createRange();
        r.setStart(node, Math.min(off, node.nodeType === 3 ? node.length : node.childNodes.length));
        r.collapse(true); sel.removeAllRanges(); sel.addRange(r);
      }
    }
    function blockOf(node) {
      while (node && node !== body) { if (node.nodeType === 1 && BLOCKS.has(node.tagName)) return node; node = node.parentNode; }
      return null;
    }
    function toggleBlock(tag) {
      const b = blockOf(getSelection().anchorNode);
      const inside = b && (b.closest(tag) && body.contains(b.closest(tag)));
      exec('formatBlock', inside ? '<p>' : '<' + tag + '>');
    }
    function inlineCode() {
      const s = getSelection();
      if (!s.rangeCount || s.isCollapsed) return;
      const text = s.toString();
      const code = document.createElement('code');
      code.textContent = text;
      exec('insertHTML', code.outerHTML);
    }
    function refreshTools() {
      const on = (n, v) => tools.querySelector('[data-t="' + n + '"]')?.classList.toggle('on', !!v);
      try {
        on('bold', document.queryCommandState('bold'));
        on('italic', document.queryCommandState('italic'));
        on('ul', document.queryCommandState('insertUnorderedList'));
        on('ol', document.queryCommandState('insertOrderedList'));
      } catch (_) { /* ignore */ }
      const b = blockOf(getSelection().anchorNode);
      on('quote', b && b.closest('blockquote'));
      const t = b ? b.tagName.toLowerCase() : 'p';
      styleSel.value = ['h2', 'h3', 'h4'].includes(t) ? t : 'p';
    }
    async function addLink() {
      remember();
      const s = getSelection();
      const a = s.anchorNode && (s.anchorNode.nodeType === 1 ? s.anchorNode : s.anchorNode.parentElement)?.closest('a');
      const rect = s.rangeCount ? s.getRangeAt(0).getBoundingClientRect() : null;
      const url = await ask('Paste a link, or a site page like /usd-to-kes/', a ? a.getAttribute('href') : '', rect);
      body.focus(); restore();
      if (url === null) return;
      if (!url) { if (a) { const r = document.createRange(); r.selectNodeContents(a); s.removeAllRanges(); s.addRange(r); } exec('unlink'); return; }
      const href = /^(https?:|mailto:|\/|#)/i.test(url) ? url : 'https://' + url;
      if (a) { a.setAttribute('href', href); bodyChanged(); return; }
      if (s.isCollapsed) { const link = h('a', { href }, url); exec('insertHTML', link.outerHTML); }
      else exec('createLink', href);
    }

    // --- images
    function pickImage(then) {
      const input = h('input', { type: 'file', accept: 'image/jpeg,image/png,image/webp,image/gif' });
      input.addEventListener('change', () => { if (input.files[0]) upload(input.files[0]).then(r => r && then(r)); });
      input.click();
    }
    async function upload(f) {
      if (f.size > 8 * 1024 * 1024) { toast('Images can be up to 8 MB.', true); return null; }
      const fd = new FormData();
      fd.append('file', f);
      toast('Uploading ' + f.name + '…');
      try { const r = await api('POST', 'images', fd, true); toast('Image added.'); return r; } catch (e) { toast(e.message, true); return null; }
    }
    async function setCover(r) {
      post.cover = r.path;
      drawCover(); changed();
      const alt = await ask('Describe the cover photo (for screen readers and Google)', post.coverAlt);
      if (alt != null) { post.coverAlt = alt; drawCover(); changed(); }
    }
    async function insertImage(r) {
      body.focus(); restore();
      const img = h('img', { src: r.url, alt: '' });
      exec('insertHTML', img.outerHTML + '<p><br></p>');
      const placed = [...body.querySelectorAll('img')].find(i => i.getAttribute('src') === r.url && !i.dataset.done);
      const alt = await ask('Describe the image (for screen readers and Google)', '');
      if (placed) { placed.dataset.done = '1'; placed.setAttribute('alt', alt || ''); delete placed.dataset.done; bodyChanged(); }
    }

    // --- typing shortcuts like Substack's: "## " heading, "> " quote, "- " list, "1. " numbered, "---" divider
    body.addEventListener('keydown', e => {
      const mod = e.ctrlKey || e.metaKey;
      if (mod && e.key.toLowerCase() === 'k') { e.preventDefault(); addLink(); return; }
      if (mod && e.key.toLowerCase() === 'b') { e.preventDefault(); exec('bold'); return; }
      if (mod && e.key.toLowerCase() === 'i') { e.preventDefault(); exec('italic'); return; }
      if (e.key === ' ' || e.key === 'Enter') {
        const s = getSelection();
        const b = blockOf(s.anchorNode);
        if (!b || !['P', 'DIV'].includes(b.tagName) || !s.isCollapsed) return;
        const text = b.textContent;
        const rules = e.key === ' '
          ? { '#': 'h2', '##': 'h2', '###': 'h3', '####': 'h4', '>': 'blockquote', '-': 'ul', '*': 'ul', '1.': 'ol' }
          : { '---': 'hr', '***': 'hr' };
        const what = rules[text];
        if (!what) return;
        e.preventDefault();
        b.textContent = '';
        b.append(document.createElement('br'));
        const r = document.createRange(); r.setStart(b, 0); r.collapse(true); s.removeAllRanges(); s.addRange(r);
        if (what === 'ul') exec('insertUnorderedList');
        else if (what === 'ol') exec('insertOrderedList');
        else if (what === 'hr') { exec('insertHorizontalRule'); }
        else exec('formatBlock', '<' + what + '>');
      }
    });
    /** Keeps every line in its own paragraph, so headings, lists and quotes always apply to one line. */
    function tidy() {
      if (!body.firstChild) { body.append(h('p', null, h('br'))); return; }
      let p = null;
      for (const n of [...body.childNodes]) {
        const loose = n.nodeType === 3 ? n.nodeValue.trim() !== '' || p : n.nodeType === 1 && !BLOCKS.has(n.tagName) && n.tagName !== 'IMG';
        if (loose) {
          if (!p) { p = document.createElement('p'); body.insertBefore(p, n); }
          const sel = getSelection(); const inside = sel.anchorNode && (sel.anchorNode === n || n.contains(sel.anchorNode));
          const off = sel.anchorOffset;
          const node = sel.anchorNode;
          p.append(n);
          if (inside) { const r = document.createRange(); r.setStart(node, Math.min(off, node.nodeType === 3 ? node.length : node.childNodes.length)); r.collapse(true); sel.removeAllRanges(); sel.addRange(r); }
        } else p = null;
      }
    }
    body.addEventListener('focus', tidy);
    body.addEventListener('input', () => { tidy(); unnest(); bodyChanged(); });
    body.addEventListener('paste', e => {
      const files = [...(e.clipboardData?.files || [])].filter(f => f.type.startsWith('image/'));
      if (files.length) { e.preventDefault(); files.forEach(f => upload(f).then(r => r && insertImage(r))); return; }
      const html = e.clipboardData?.getData('text/html');
      if (!html) return;  // plain text pastes as plain text
      e.preventDefault();
      const div = h('div'); div.append(cleanHtml(html));
      exec('insertHTML', div.innerHTML);
    });
    body.addEventListener('drop', e => {
      const files = [...(e.dataTransfer?.files || [])].filter(f => f.type.startsWith('image/'));
      if (!files.length) return;
      e.preventDefault();
      const pos = document.caretRangeFromPoint ? document.caretRangeFromPoint(e.clientX, e.clientY) : null;
      if (pos) { const s = getSelection(); s.removeAllRanges(); s.addRange(pos); remember(); }
      files.forEach(f => upload(f).then(r => r && insertImage(r)));
    });
    body.addEventListener('click', e => {
      body.querySelectorAll('img.sel').forEach(i => i.classList.remove('sel'));
      if (e.target.tagName === 'IMG') {
        e.target.classList.add('sel');
        const img = e.target;
        ask('Describe the image (leave empty to keep, type "delete" to remove it)', img.getAttribute('alt'), img.getBoundingClientRect()).then(v => {
          img.classList.remove('sel');
          if (v == null) return;
          if (v.toLowerCase() === 'delete') img.remove(); else img.setAttribute('alt', v);
          bodyChanged();
        });
      }
    });
    document.addEventListener('keydown', function keys(e) {
      if (!document.body.contains(body)) { document.removeEventListener('keydown', keys); return; }
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 's') { e.preventDefault(); status === 'published' || status === 'scheduled' ? update() : saveDraft(true); }
    });

    // --- state and saving
    function currentBody() {
      if (sourceMode) return source.value;
      return bodyDirty ? toMarkdown(body) : post.body;
    }
    function snapshot() { return Object.assign({}, post, { body: currentBody() }); }
    function bodyChanged() { bodyDirty = true; changed(); }
    function changed() {
      dirty = true;
      try { localStorage.setItem(backupKey, JSON.stringify({ at: Date.now(), post: snapshot() })); } catch (_) { /* storage full */ }
      paint();
      clearTimeout(autosaveTimer);
      if (status === 'new' || status === 'draft') autosaveTimer = setTimeout(() => saveDraft(false), 2500);
    }
    function paint() {
      const n = words(sourceMode ? source.value : body.innerText || '');
      wc.textContent = n.toLocaleString() + ' words · ' + Math.max(1, Math.round(n / 220)) + ' min read';
      const label = { new: 'New post', draft: 'Draft', scheduled: 'Scheduled', published: 'Published' }[status];
      state.textContent = label + ' · ' + (saving ? 'Saving…' : dirty ? (status === 'published' || status === 'scheduled' ? 'Unpublished changes' : (post.title.trim() ? 'Unsaved' : 'Add a title to save')) : (status === 'new' ? 'Not saved yet' : 'Saved'));
      primary.textContent = status === 'published' ? 'Update' : status === 'scheduled' ? 'Update' : 'Continue';
      primary.onclick = status === 'published' || status === 'scheduled' ? update : () => settings(true);
      menu.querySelector('[data-v=unpublish]').hidden = !(status === 'published' || status === 'scheduled');
      menu.querySelector('[data-v=view]').hidden = status !== 'published';
      menu.querySelector('[data-v=delete]').hidden = !post.file;
      menu.querySelector('[data-v=source]').textContent = sourceMode ? 'Back to the editor' : 'Edit as Markdown';
      byline.lastChild.lastChild.textContent = LANG_LABEL[lang] + ' · ' + SECTION_LABEL[post.section];
      authorName.textContent = post.author;
    }
    leaveGuard = () => !dirty || confirm('You have unsaved changes. Leave anyway?');

    async function save(action) {
      if (!post.title.trim()) { toast('Give the post a title first.', true); title.focus(); return false; }
      clearTimeout(autosaveTimer);
      saving = true; paint();
      const sent = snapshot();
      try {
        const r = await api('POST', 'posts?action=' + action, sent);
        post.body = sent.body;
        if (!sourceMode) { bodyDirty = false; }
        // Typing during the save keeps the post marked unsaved; otherwise it's saved.
        const same = JSON.stringify(snapshot()) === JSON.stringify(sent);
        post.file = r.file;
        post.draft = action !== 'publish';
        status = r.status;
        if (same) dirty = false;
        try { localStorage.removeItem(backupKey); } catch (_) { /* ignore */ }
        const target = '#/edit/' + lang + '/' + r.file;
        if (location.hash !== target) { history.replaceState(null, '', target); current = target; }
        if (!r.ok) toast(r.message, true);
        return r;
      } catch (e) {
        toast(e.message, true);
        return false;
      } finally {
        saving = false; paint();
      }
    }
    async function saveDraft(loud) {
      if (!post.title.trim() || saving) return;
      const r = await save('draft');
      if (r && r.ok && loud) toast(r.message);
    }
    async function update() {
      const r = await save('publish');
      if (r && r.ok) toast(r.message);
    }

    async function more(v) {
      if (v === 'view') window.open(BASE + (lang === 'en' ? '' : lang + '/') + 'blog/' + (post.slug || slugify(post.title)) + '/', '_blank', 'noopener');
      if (v === 'source') {
        if (!sourceMode) {
          source.value = currentBody(); sourceMode = true; body.hidden = true; source.hidden = false; tools.style.visibility = 'hidden';
          source.oninput = () => { dirty = true; changed(); };
          source.focus();
        } else {
          try {
            const r = await api('POST', 'render', { markdown: source.value });
            post.body = source.value; bodyDirty = false;
            body.replaceChildren(cleanHtml(r.html));
            sourceMode = false; body.hidden = false; source.hidden = true; tools.style.visibility = '';
          } catch (e) { toast(e.message, true); }
        }
        paint();
      }
      if (v === 'unpublish') {
        if (!await confirmBox('Unpublish this post?', 'It goes back to your drafts and comes off the site at the next update.', 'Unpublish')) return;
        const r = await save('unpublish');
        if (r && r.ok) toast('Back in drafts. ' + r.message);
      }
      if (v === 'delete') {
        if (!await confirmBox('Delete this post?', 'It will be removed for good' + (status === 'published' ? ' and taken off the site' : '') + '. Its history stays in your GitHub repo.', 'Delete', true)) return;
        try {
          const r = await api('DELETE', 'posts/' + lang + '/' + post.file);
          dirty = false;
          try { localStorage.removeItem(backupKey); } catch (_) { /* ignore */ }
          toast(r.message, !r.ok);
          location.hash = '#/';
        } catch (e) { toast(e.message, true); }
      }
    }

    function preview() {
      // Posted in a new tab so unsaved and published-but-changed posts can be checked before anyone sees them.
      const form = h('form', { method: 'post', action: BASE + 'admin/preview', target: '_blank' },
        h('input', { type: 'hidden', name: 'csrf', value: cfg.csrf }),
        h('input', { type: 'hidden', name: 'post', value: JSON.stringify(Object.assign(snapshot(), { title: post.title || 'Untitled' })) }));
      document.body.append(form);
      form.submit();
      form.remove();
    }

    // --- settings and publishing drawer (Substack's "Continue" step)
    function settings(publishing) {
      const d = post;
      let when = status === 'scheduled' ? 'later' : 'now';
      const field = (label, input, hint) => h('div', { class: 'field' }, h('label', null, label), input, hint ? h('div', { class: 'hint' }, hint) : null);
      const text = (key, placeholder, type) => {
        const i = h('input', { type: type || 'text', value: d[key] || '', placeholder: placeholder || '' });
        i.addEventListener('input', () => { d[key] = i.value; changed(); refresh(); });
        return i;
      };
      // audience chips
      const chips = h('div', { class: 'chips' }, ...cfg.topics.map(t => {
        const c = h('button', { type: 'button', class: 'chip' + (d.topics.includes(t.id) ? ' on' : ''), 'aria-pressed': String(d.topics.includes(t.id)) }, t.label);
        c.addEventListener('click', () => {
          if (d.topics.includes(t.id)) d.topics = d.topics.filter(x => x !== t.id);
          else if (d.topics.length < 2) d.topics = [...d.topics, t.id];
          else { toast('Pick up to two.'); return; }
          c.classList.toggle('on', d.topics.includes(t.id)); c.setAttribute('aria-pressed', String(d.topics.includes(t.id)));
          changed();
        });
        return c;
      }));
      const sectionSeg = h('div', { class: 'seg', role: 'group' }, ...SECTIONS.map(([id, label]) => {
        const b = h('button', { type: 'button', class: d.section === id ? 'on' : '' }, label);
        b.addEventListener('click', () => { d.section = id; sectionSeg.querySelectorAll('button').forEach(x => x.classList.toggle('on', x === b)); changed(); refresh(); });
        return b;
      }));
      // when
      const dateIn = h('input', { type: 'date', value: (d.date || '').slice(0, 10), min: todayUtc() });
      const timeIn = h('input', { type: 'time', value: d.date.length > 10 ? d.date.slice(11, 16) : '' });
      dateIn.addEventListener('input', refresh); timeIn.addEventListener('input', refresh);
      const laterBox = h('div', { hidden: when !== 'later' }, h('div', { class: 'field pair' }, dateIn, timeIn),
        h('div', { class: 'hint' }, 'Times are UTC. A scheduled post goes live in the first site rebuild on that day (every night around 03:17 UTC, or sooner if you publish something else).'));
      const whenSeg = h('div', { class: 'seg', role: 'group' }, ...[['now', 'Publish now'], ['later', 'Schedule']].map(([id, label]) => {
        const b = h('button', { type: 'button', class: when === id ? 'on' : '' }, label);
        b.addEventListener('click', () => { when = id; whenSeg.querySelectorAll('button').forEach(x => x.classList.toggle('on', x === b)); laterBox.hidden = id !== 'later'; refresh(); });
        return b;
      }));
      // SEO
      const slugIn = h('input', { type: 'text', value: d.slug || slugify(d.title) });
      slugIn.addEventListener('input', () => { slugTouched = true; d.slug = slugify(slugIn.value); changed(); refresh(); });
      const desc = h('textarea', null); desc.value = d.description;
      const descCount = h('span', { class: 'count' });
      desc.addEventListener('input', () => { d.description = desc.value.replace(/\n/g, ' '); sub.value = d.description; grow(sub); changed(); refresh(); });
      const gp = h('div', { class: 'gpreview', 'aria-label': 'How it may look in Google' }, h('div', { class: 'u' }), h('div', { class: 'h' }), h('div', { class: 's' }));
      const authorSel = h('select', null, ...[...new Set([d.author, ...cfg.authors.map(a => a.name)])].filter(Boolean).map(n => h('option', { value: n, selected: n === d.author }, n)));
      authorSel.addEventListener('change', () => { d.author = authorSel.value; changed(); });
      const go = h('button', { class: 'btn primary' });
      const saveBtn = h('button', { class: 'btn' }, status === 'published' || status === 'scheduled' ? 'Save changes' : 'Save draft');

      function refresh() {
        const slug = d.slug || slugify(d.title) || 'your-post';
        gp.children[0].textContent = location.host + BASE + (lang === 'en' ? '' : lang + '/') + 'blog/' + slug + '/';
        gp.children[1].textContent = (d.title || 'Your title') + ' | MonitoRate';
        gp.children[2].textContent = d.description || 'Your subtitle shows here. Aim for 120 to 160 characters.';
        const n = d.description.length;
        descCount.textContent = n + ' / 160';
        descCount.classList.toggle('bad', n > 0 && (n < 70 || n > 170));
        go.textContent = when === 'later' ? 'Schedule' : (status === 'published' ? 'Update' : 'Publish now');
      }
      refresh();

      const translation = lang !== 'en' ? [
        h('h3', null, 'Translation'),
        field('English post this translates', text('translationOf', 'e.g. pay-in-local-currency'), 'The end of the English post\'s web address. Links the versions together for Google.'),
      ] : [];

      const close = () => scrim.remove();
      const scrim = h('div', { class: 'scrim', onclick: e => { if (e.target === scrim) close(); } });
      const drawer = h('div', { class: 'drawer', role: 'dialog', 'aria-modal': 'true', 'aria-label': 'Post settings' },
        h('h2', null, publishing ? 'Ready to publish?' : 'Post settings'),
        h('p', { class: 'muted' }, publishing ? 'Check how it will look, then publish to your site.' : 'Saved with the post.'),
        h('h3', null, 'Who is it for?'), chips, h('div', { class: 'hint' }, 'One or two. Each audience has its own page and feed.'),
        h('h3', null, 'Section'), sectionSeg,
        publishing && status !== 'published' ? [h('h3', null, 'When'), whenSeg, laterBox] : null,
        h('h3', null, 'Search and social'),
        h('div', { class: 'field' }, h('label', null, 'Description ', descCount), desc, h('div', { class: 'hint' }, 'Same as the subtitle. Shown in Google, on social cards and on the blog page.')),
        field('Web address', slugIn, status === 'published' ? 'Changing this after publishing breaks old links.' : null),
        gp,
        h('h3', null, 'Byline and cover'),
        field('Author', authorSel, 'Add writers in content/authors.yml.'),
        field('Cover description', text('coverAlt', 'What the photo shows'), 'Read by screen readers and Google Images.'),
        field('Photographer', text('coverCredit', 'e.g. Brett Wharton')),
        field('Photographer\'s page', text('coverCreditUrl', 'https://unsplash.com/@…', 'url')),
        h('h3', null, 'Extras'),
        field('Live example under the post', text('example', 'SEND 500 GBP KES'), 'Scenario (SEND, RECEIVE or TRAVEL), amount, from, to. Shown in each reader\'s currency.'),
        field('Last updated', text('updated', '', 'date'), 'Set it when you change the facts in a post, so Google sees it\'s fresh.'),
        translation,
        h('div', { class: 'dfoot' },
          h('button', { class: 'btn ghost', onclick: close }, publishing ? 'Keep editing' : 'Done'),
          publishing ? saveBtn : null, publishing ? go : null));
      scrim.append(drawer);
      document.body.append(scrim);

      saveBtn.addEventListener('click', async () => {
        const r = status === 'published' || status === 'scheduled' ? await save('publish') : await save('draft');
        if (r) { toast(r.message, !r.ok); close(); }
      });
      go.addEventListener('click', async () => {
        if (lang === 'en' && !d.topics.length) { toast('Pick who the post is for first.', true); return; }
        if (!d.description.trim()) { toast('Add a description (the subtitle) first.', true); desc.focus(); return; }
        if (when === 'later') {
          if (!dateIn.value || dateIn.value <= todayUtc()) { toast('Pick a date after today (UTC) to schedule.', true); return; }
          d.date = dateIn.value + (timeIn.value ? 'T' + timeIn.value : '');
        } else if (status !== 'published') {
          // Publishing now: today, with the time for news so Google News gets it.
          d.date = d.section === 'news' ? new Date().toISOString().slice(0, 16) : todayUtc();
        }
        go.disabled = true;
        const r = await save('publish');
        go.disabled = false;
        if (r && r.ok) { close(); toast(r.message); if (wasDraft) setTimeout(() => { location.hash = '#/'; }, 900); }
      });
    }

    // Offer back unsaved work left in this browser (a closed tab or a lost connection).
    try {
      const b = JSON.parse(localStorage.getItem(backupKey) || 'null');
      if (b && b.post && (b.post.body !== post.body || b.post.title !== post.title) && (b.post.title || b.post.body.trim())) {
        if (await confirmBox('Restore unsaved changes?', 'This browser kept changes from ' + new Date(b.at).toLocaleString() + ' that were never saved.', 'Restore')) {
          Object.assign(post, b.post, { file: post.file });
          title.value = post.title; sub.value = post.description; grow(title); grow(sub);
          const r = await api('POST', 'render', { markdown: post.body });
          body.replaceChildren(cleanHtml(r.html));
          drawCover();
          changed();
        } else localStorage.removeItem(backupKey);
      }
    } catch (_) { /* ignore */ }
    paint();
  }

  route();
})();
