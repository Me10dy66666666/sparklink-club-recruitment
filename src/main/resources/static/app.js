'use strict';

/* ============================================================
   星火招新 SparkLink · 前端应用
   原生 JavaScript 单页应用，无外部依赖
   ============================================================ */

const REPO_URL = 'https://github.com/Me10dy66666666/sparklink-club-recruitment';

const TONE_BY_ACCENT = {
    '#FF6B3D': 'tone-coral',
    '#2B4CFF': 'tone-blue',
    '#F2B705': 'tone-amber',
    '#13A36E': 'tone-green',
    '#0E8F8F': 'tone-teal',
    '#7A4DFF': 'tone-violet',
    '#D9480F': 'tone-rust',
    '#E64980': 'tone-pink'
};

const STATUS_ORDER = ['PENDING', 'INTERVIEW', 'ACCEPTED', 'REJECTED', 'WITHDRAWN'];
const STATUS_LABELS = {
    PENDING: '待审核',
    INTERVIEW: '面试中',
    ACCEPTED: '已录取',
    REJECTED: '未通过',
    WITHDRAWN: '已撤回'
};

const ICONS = {
    search: '<svg aria-hidden="true" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="m20 20-3.2-3.2"/></svg>',
    logout: '<svg aria-hidden="true" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M10 17l5-5-5-5"/><path d="M15 12H3"/><path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4"/></svg>',
    plus: '<svg aria-hidden="true" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>',
    send: '<svg aria-hidden="true" viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 2 11 13"/><path d="M22 2l-7 20-4-9-9-4 20-7z"/></svg>',
    arrow: '<svg aria-hidden="true" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14"/><path d="m13 6 6 6-6 6"/></svg>',
    spark: '<svg aria-hidden="true" viewBox="0 0 24 24" width="16" height="16" fill="currentColor"><path d="M12 1.8l2.6 6.4 6.8 1.1-5 4.7 1.3 6.8L12 17.5l-5.7 3.3L7.6 14l-5-4.7 6.8-1.1L12 1.8z"/></svg>'
};

const state = {
    user: null,
    csrf: null,
    meta: null,
    clubs: [],
    recruitments: [],
    catalogAt: 0,
    routeSeq: 0,
    activeView: 'home',
    currentClub: null,
    clubCategory: 'ALL',
    clubQuery: '',
    jobCategory: 'ALL',
    jobQuery: '',
    jobOnlyAccepting: false,
    myApplications: [],
    adminRecruitments: [],
    adminApplications: [],
    adminTab: 'applications',
    adminStatusFilter: 'ALL',
    adminRecruitmentFilter: 'ALL',
    aiMessages: [],
    aiLoading: false,
    pendingAuthAction: null,
    authMode: 'login',
    modalOpen: false,
    modalType: null,
    lastFocused: null,
    confirmHandler: null,
    currentApplyId: null,
    modalApplicationId: null,
    modalRecruitmentId: null
};

/* ---------- 基础工具 ---------- */

function $(selector, root = document) {
    return root.querySelector(selector);
}

function $$(selector, root = document) {
    return Array.from(root.querySelectorAll(selector));
}

function esc(value) {
    return String(value === null || value === undefined ? '' : value)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function truncate(text, max) {
    const clean = String(text || '').replace(/\s+/g, ' ').trim();
    return clean.length > max ? clean.slice(0, max) + '…' : clean;
}

function pad2(number) {
    return String(number).padStart(2, '0');
}

function fmtDate(dateStr) {
    if (!dateStr) {
        return '待定';
    }
    const parts = String(dateStr).split('-');
    if (parts.length !== 3) {
        return String(dateStr);
    }
    return parts[0] + '.' + parts[1] + '.' + parts[2];
}

function fmtDateTime(iso) {
    if (!iso) {
        return '';
    }
    const date = new Date(iso);
    if (Number.isNaN(date.getTime())) {
        return String(iso);
    }
    return (date.getMonth() + 1) + '月' + date.getDate() + '日 ' + pad2(date.getHours()) + ':' + pad2(date.getMinutes());
}

function todayIso() {
    const now = new Date();
    return now.getFullYear() + '-' + pad2(now.getMonth() + 1) + '-' + pad2(now.getDate());
}

function initialOf(name) {
    const text = String(name || '').trim();
    return text ? text.slice(0, 1).toUpperCase() : '同';
}

function toneByAccent(accent) {
    return TONE_BY_ACCENT[String(accent || '').toUpperCase()] || 'tone-coral';
}

function renderBadge(text, accent, extra) {
    return '<span class="club-badge ' + toneByAccent(accent) + ' ' + (extra || '') + '">' + esc(text || '社') + '</span>';
}

function deadlineLabel(recruitment) {
    if (!recruitment.accepting) {
        return recruitment.status === 'CLOSED' ? '已关闭' : '已截止';
    }
    if (recruitment.daysLeft <= 0) {
        return '今天截止';
    }
    return '还剩 ' + recruitment.daysLeft + ' 天';
}

function statusClass(status) {
    return 'status-' + String(status || '').toLowerCase();
}

function emptyState(mark, title, text, actionHtml) {
    return '<div class="empty-state"><div class="empty-mark" aria-hidden="true">' + esc(mark) + '</div>'
        + '<h3 class="empty-title">' + esc(title) + '</h3><p>' + esc(text) + '</p>'
        + (actionHtml || '') + '</div>';
}

function fatalErrorView(error) {
    return '<div class="gate-wrap"><div class="gate-card"><div class="gate-art" aria-hidden="true">!</div>'
        + '<h1>招新摊位暂时没支起来</h1>'
        + '<p>' + esc(error && error.message ? error.message : '加载数据时遇到了一点问题，请稍后再试。') + '</p>'
        + '<div class="gate-actions"><button class="btn btn-primary" type="button" data-action="reload-app">重新加载</button></div>'
        + '</div></div>';
}

function notFoundView(message) {
    return '<div class="notfound-view container"><div class="notfound-card">'
        + '<p class="notfound-code">404</p><p class="eyebrow">LOST IN THE CLUB FAIR</p>'
        + '<h1>这个摊位好像走丢了</h1>'
        + '<p>' + esc(message || '你要找的页面可能被搬去了别的角落，或者链接写得不太对。不如回首页重新逛逛？') + '</p>'
        + '<div class="hero-actions"><a class="btn btn-primary" href="#/">回到首页</a>'
        + '<a class="btn btn-outline" href="#/recruitments">看看招新岗位</a></div>'
        + '</div></div>';
}

/* ---------- 网络层 ---------- */

class ApiError extends Error {
    constructor(message, status, code) {
        super(message);
        this.name = 'ApiError';
        this.status = status;
        this.code = code || 'ERROR';
        this.fieldErrors = null;
    }
}

async function refreshCsrf() {
    const response = await fetch('/api/auth/csrf', { credentials: 'same-origin', cache: 'no-store' });
    if (!response.ok) {
        throw new ApiError('无法获取安全令牌，请刷新页面重试', response.status, 'CSRF_FETCH_FAILED');
    }
    state.csrf = await response.json();
    return state.csrf;
}

async function request(path, options = {}, retried = false) {
    const method = String(options.method || 'GET').toUpperCase();
    const opts = {
        method,
        credentials: 'same-origin',
        headers: Object.assign({ Accept: 'application/json' }, options.headers || {})
    };
    if (options.body !== undefined && options.body !== null) {
        if (options.body instanceof URLSearchParams || options.body instanceof FormData) {
            opts.body = options.body;
        } else {
            opts.headers['Content-Type'] = 'application/json';
            opts.body = JSON.stringify(options.body);
        }
    }
    if (method !== 'GET' && method !== 'HEAD' && state.csrf) {
        opts.headers[state.csrf.headerName || 'X-XSRF-TOKEN'] = state.csrf.token;
    }
    let response;
    try {
        response = await fetch(path, opts);
    } catch (error) {
        throw new ApiError('网络好像开小差了，请检查连接后重试', 0, 'NETWORK_ERROR');
    }
    let data = null;
    const contentType = response.headers.get('content-type') || '';
    if (contentType.includes('application/json')) {
        try {
            data = await response.json();
        } catch (error) {
            data = null;
        }
    }
    if (!response.ok) {
        if (response.status === 403 && data && data.code === 'CSRF_INVALID' && !retried) {
            try {
                await refreshCsrf();
            } catch (error) {
                // 令牌刷新失败时继续抛出原始错误
            }
            return request(path, options, true);
        }
        const apiError = new ApiError(
            (data && data.message) || ('请求失败（' + response.status + '）'),
            response.status,
            (data && data.code) || 'ERROR'
        );
        if (data && data.fieldErrors) {
            apiError.fieldErrors = data.fieldErrors;
        }
        throw apiError;
    }
    return data;
}

function api(path, options) {
    return request(path, options || {}, false);
}

async function ensureCatalog(force = false, maxAgeMs = 1200) {
    if (!force && state.meta && state.clubs.length >= 0 && Date.now() - state.catalogAt < maxAgeMs) {
        return;
    }
    const [meta, clubs, recruitments] = await Promise.all([
        api('/api/meta'),
        api('/api/clubs'),
        api('/api/recruitments')
    ]);
    state.meta = meta;
    state.clubs = clubs;
    state.recruitments = recruitments;
    state.catalogAt = Date.now();
}

function invalidateCatalog() {
    state.catalogAt = 0;
}

/* ---------- 轻提示 ---------- */

function toast(message, type = 'info') {
    const root = $('#toast-root');
    if (!root) {
        return;
    }
    const node = document.createElement('div');
    node.className = 'toast toast-' + type;
    const mark = type === 'success' ? '✓' : (type === 'error' ? '!' : 'i');
    node.innerHTML = '<span class="toast-icon" aria-hidden="true">' + mark + '</span><span>' + esc(message) + '</span>';
    root.appendChild(node);
    window.setTimeout(() => {
        node.classList.add('is-leaving');
        window.setTimeout(() => node.remove(), 230);
    }, type === 'error' ? 4600 : 3400);
}

/* ---------- 按钮忙碌状态 ---------- */

function setBusy(button, busy, busyText) {
    if (!button) {
        return;
    }
    if (busy) {
        if (!button.dataset.idleHtml) {
            button.dataset.idleHtml = button.innerHTML;
        }
        button.disabled = true;
        button.classList.add('is-loading');
        button.textContent = busyText || '处理中…';
    } else {
        button.disabled = false;
        button.classList.remove('is-loading');
        if (button.dataset.idleHtml) {
            button.innerHTML = button.dataset.idleHtml;
            delete button.dataset.idleHtml;
        }
    }
}

function clearFormErrors(form) {
    if (!form) {
        return;
    }
    $$('.field-error', form).forEach((el) => {
        el.textContent = '';
        el.hidden = true;
    });
    $$('.is-invalid', form).forEach((el) => el.classList.remove('is-invalid'));
    $$('.form-error, .modal-inline-error', form).forEach((el) => {
        el.textContent = '';
        el.hidden = true;
    });
}

function setFieldError(form, name, message) {
    if (!form) {
        return;
    }
    const holder = $('[data-error-for="' + name + '"]', form);
    if (holder) {
        holder.textContent = message || '';
        holder.hidden = !message;
    }
    const input = form.querySelector('[name="' + name + '"]');
    if (input) {
        input.classList.toggle('is-invalid', Boolean(message));
    }
}

function showFormError(form, message, selector = '.form-error, .modal-inline-error') {
    if (!form) {
        return;
    }
    const box = form.querySelector(selector);
    if (box) {
        box.textContent = message;
        box.hidden = false;
    }
}

function applyServerFieldErrors(form, fieldErrors) {
    if (!form || !fieldErrors) {
        return;
    }
    Object.keys(fieldErrors).forEach((name) => setFieldError(form, name, fieldErrors[name]));
}

/* ---------- 弹窗 ---------- */

function openModal(options) {
    const root = $('#modal-root');
    if (!root) {
        return;
    }
    if (!state.modalOpen) {
        state.lastFocused = document.activeElement;
    }
    const sizeClass = options.size === 'lg' ? ' modal-lg' : (options.size === 'sm' ? ' modal-sm' : '');
    const subtitle = options.subtitle ? '<p class="modal-sub">' + esc(options.subtitle) + '</p>' : '';
    const foot = options.foot ? '<div class="modal-foot" id="modal-foot">' + options.foot + '</div>' : '';
    root.innerHTML = '<div class="modal-overlay" data-modal-overlay>'
        + '<div class="modal-dialog' + sizeClass + '" role="dialog" aria-modal="true" aria-labelledby="modal-title">'
        + '<div class="modal-head"><div>'
        + (options.kicker ? '<p class="modal-kicker">' + esc(options.kicker) + '</p>' : '')
        + '<h2 class="modal-title" id="modal-title">' + esc(options.title || '') + '</h2>' + subtitle
        + '</div><button class="modal-close" type="button" data-action="close-modal" aria-label="关闭弹窗">×</button></div>'
        + '<div class="modal-body">' + (options.body || '') + '</div>'
        + foot + '</div></div>';
    state.modalOpen = true;
    state.modalType = options.type || null;
    state.confirmHandler = options.onConfirm || null;
    document.body.classList.add('modal-open');
    const dialog = $('.modal-dialog', root);
    if (dialog) {
        dialog.scrollTop = 0;
    }
    if (typeof options.onMount === 'function') {
        options.onMount();
    }
    if (!options.noAutoFocus) {
        const autofocus = $('[autofocus]', root) || $('input:not([type="hidden"]):not([disabled]), textarea:not([disabled]), select:not([disabled])', root);
        if (autofocus) {
            window.setTimeout(() => autofocus.focus(), 40);
        }
    }
}

function closeModal() {
    const root = $('#modal-root');
    if (!root) {
        return;
    }
    const wasOpen = state.modalOpen;
    root.innerHTML = '';
    state.modalOpen = false;
    state.modalType = null;
    state.confirmHandler = null;
    state.pendingAuthAction = null;
    document.body.classList.remove('modal-open');
    if (wasOpen && state.lastFocused && typeof state.lastFocused.focus === 'function' && document.contains(state.lastFocused)) {
        state.lastFocused.focus();
    }
    state.lastFocused = null;
}

/* ---------- 头部与路由 ---------- */

function parseHash() {
    const raw = location.hash.startsWith('#') ? location.hash.slice(1) : location.hash;
    const cleaned = raw.replace(/^\/?/, '');
    const pieces = cleaned.split('?');
    const segments = pieces[0].split('/').filter(Boolean);
    const query = new URLSearchParams(pieces[1] || '');
    return { segments, query };
}

function currentViewName() {
    const { segments } = parseHash();
    return segments[0] || 'home';
}

function navLinks() {
    const user = state.user;
    const links = [
        { key: 'home', label: '首页', href: '#/' },
        { key: 'clubs', label: '社团广场', href: '#/clubs' },
        { key: 'recruitments', label: '招新岗位', href: '#/recruitments' },
        { key: 'assistant', label: '招新小助手', href: '#/assistant' }
    ];
    if (user && user.role === 'CLUB_ADMIN') {
        links.push({ key: 'admin', label: '社团工作台', href: '#/admin' });
    } else {
        links.push({ key: 'me', label: '我的报名', href: '#/me' });
    }
    return links;
}

function activeNavKey() {
    const view = currentViewName();
    if (view === 'clubs') {
        return 'clubs';
    }
    if (view === 'recruitments') {
        return 'recruitments';
    }
    if (view === 'assistant') {
        return 'assistant';
    }
    if (view === 'me') {
        return 'me';
    }
    if (view === 'admin') {
        return 'admin';
    }
    return 'home';
}

function renderHeader() {
    const active = activeNavKey();
    const links = navLinks();
    const navHtml = links.map((link) => '<a class="nav-link' + (link.key === active ? ' is-active' : '') + '" href="' + link.href + '"'
        + (link.key === active ? ' aria-current="page"' : '') + '>' + esc(link.label) + '</a>').join('');
    const nav = $('#main-nav');
    if (nav) {
        nav.innerHTML = navHtml;
    }

    const actions = $('#header-actions');
    const user = state.user;
    if (actions) {
        if (user) {
            const home = user.role === 'CLUB_ADMIN' ? '#/admin' : '#/me';
            actions.innerHTML = '<a class="header-user" href="' + home + '" title="' + (user.role === 'CLUB_ADMIN' ? '进入社团工作台' : '查看我的报名') + '">'
                + '<span class="avatar" aria-hidden="true">' + esc(initialOf(user.displayName)) + '</span>'
                + '<span class="header-user-name">' + esc(user.displayName) + '</span>'
                + '<span class="header-role">' + (user.role === 'CLUB_ADMIN' ? '管理员' : '学生') + '</span></a>'
                + '<button class="icon-btn" type="button" data-action="logout" aria-label="退出登录" title="退出登录">' + ICONS.logout + '</button>';
        } else {
            actions.innerHTML = '<button class="btn btn-sm btn-primary" type="button" data-action="open-auth" data-mode="login">登录 / 注册</button>';
        }
    }

    const mobile = $('#mobile-nav');
    if (mobile) {
        let mobileHtml = links.map((link) => '<a class="nav-link' + (link.key === active ? ' is-active' : '') + '" href="' + link.href + '">'
            + esc(link.label) + '</a>').join('');
        if (user) {
            mobileHtml += '<button class="btn btn-outline btn-block" type="button" data-action="logout">退出登录（' + esc(user.displayName) + '）</button>';
        } else {
            mobileHtml += '<button class="btn btn-primary btn-block" type="button" data-action="open-auth" data-mode="login">登录 / 注册</button>';
        }
        mobile.innerHTML = mobileHtml;
    }

    const fab = $('#assistant-fab');
    if (fab) {
        fab.hidden = active === 'assistant';
    }
}

function closeMobileMenu() {
    const toggle = $('#menu-toggle');
    const mobile = $('#mobile-nav');
    if (toggle && mobile) {
        toggle.setAttribute('aria-expanded', 'false');
        toggle.setAttribute('aria-label', '打开菜单');
        mobile.hidden = true;
    }
}

function afterRender() {
    if (state.revealObserver) {
        state.revealObserver.disconnect();
    }
    const observer = new IntersectionObserver((entries) => {
        entries.forEach((entry) => {
            if (entry.isIntersecting) {
                entry.target.classList.add('in');
                observer.unobserve(entry.target);
            }
        });
    }, { threshold: 0.06 });
    state.revealObserver = observer;
    $$('#app .reveal:not(.in)').forEach((el) => observer.observe(el));
    const fab = $('#assistant-fab');
    if (fab) {
        fab.hidden = state.activeView === 'assistant';
    }
}

async function handleRoute() {
    const seq = ++state.routeSeq;
    const { segments, query } = parseHash();
    const view = segments[0] || 'home';
    const param = segments[1] || null;
    state.activeView = view;
    closeMobileMenu();
    renderHeader();
    window.scrollTo(0, 0);
    const app = $('#app');
    try {
        if (view === 'home') {
            await loadCatalogOrFail(app, seq);
            if (seq !== state.routeSeq) {
                return;
            }
            app.innerHTML = homeView();
            afterRender();
            return;
        }
        if (view === 'clubs') {
            if (param) {
                await renderClubDetailView(app, param, seq);
            } else {
                await renderClubsView(app, seq);
            }
            return;
        }
        if (view === 'recruitments') {
            await renderRecruitmentsView(app, seq);
            return;
        }
        if (view === 'assistant') {
            renderAssistantView(app, query);
            afterRender();
            return;
        }
        if (view === 'me') {
            await renderMeView(app, seq);
            return;
        }
        if (view === 'admin') {
            await renderAdminView(app, seq);
            return;
        }
        app.innerHTML = notFoundView();
        afterRender();
    } catch (error) {
        if (seq !== state.routeSeq) {
            return;
        }
        app.innerHTML = fatalErrorView(error);
        afterRender();
    }
}

async function loadCatalogOrFail(app, seq) {
    try {
        await ensureCatalog();
    } catch (error) {
        if (seq !== state.routeSeq) {
            return;
        }
        if (!state.meta) {
            throw error;
        }
    }
}

/* ---------- 公共卡片 ---------- */

function clubCard(club) {
    const tags = (club.tags || []).slice(0, 3).map((tag) => '<span class="tag">#' + esc(tag) + '</span>').join('');
    const openText = club.openRecruitmentCount > 0 ? '在招 ' + club.openRecruitmentCount + ' 个岗位' : '暂未招新';
    return '<a class="club-card reveal ' + toneByAccent(club.accent) + '" href="#/clubs/' + club.id + '">'
        + '<div class="club-card-head">' + renderBadge(club.badge, club.accent, 'badge-lg')
        + '<span class="chip chip-category">' + esc(club.categoryLabel) + '</span></div>'
        + '<h3>' + esc(club.name) + '</h3>'
        + '<p class="club-tagline">' + esc(club.tagline) + '</p>'
        + '<div class="tag-row">' + tags + '</div>'
        + '<div class="club-card-foot"><span>' + esc(club.meetingTime) + '</span><span class="club-open-count">' + esc(openText) + '</span></div>'
        + '</a>';
}

function recruitmentCard(recruitment) {
    const accepting = Boolean(recruitment.accepting);
    const urgent = accepting && recruitment.daysLeft <= 5;
    const statusChip = accepting
        ? '<span class="chip ' + (urgent ? 'chip-urgent' : 'chip-open') + '">' + esc(deadlineLabel(recruitment)) + '</span>'
        : '<span class="chip chip-muted">' + esc(deadlineLabel(recruitment)) + '</span>';
    const primaryButton = accepting
        ? '<button class="btn btn-sm btn-primary" type="button" data-action="apply" data-id="' + recruitment.id + '">立即报名</button>'
        : '<button class="btn btn-sm btn-ghost" type="button" disabled>' + esc(recruitment.status === 'CLOSED' ? '已关闭' : '已截止') + '</button>';
    return '<article class="recruit-card reveal ' + toneByAccent(recruitment.clubAccent) + (accepting ? '' : ' is-expired') + '">'
        + '<div class="recruit-top"><span class="chip chip-category">' + esc(recruitment.categoryLabel) + '</span>' + statusChip + '</div>'
        + '<div class="recruit-club">' + renderBadge(recruitment.clubBadge, recruitment.clubAccent, 'badge-sm')
        + '<span>' + esc(recruitment.clubName) + '</span></div>'
        + '<h3 class="recruit-title"><button type="button" data-action="open-recruitment" data-id="' + recruitment.id + '">'
        + esc(recruitment.title) + '</button></h3>'
        + '<p class="recruit-desc">' + esc(recruitment.description) + '</p>'
        + '<dl class="recruit-meta"><div><dt>名额</dt><dd>' + recruitment.quota + ' 人</dd></div>'
        + '<div><dt>截止</dt><dd>' + fmtDate(recruitment.deadline) + '</dd></div></dl>'
        + '<div class="recruit-foot"><span class="muted small">' + esc(accepting ? '欢迎报名' : '已停止接收报名') + '</span>'
        + '<div class="recruit-actions"><button class="btn btn-sm btn-ghost" type="button" data-action="open-recruitment" data-id="'
        + recruitment.id + '">查看详情</button>' + primaryButton + '</div></div>'
        + '</article>';
}

function sortAcceptingFirst(recruitments) {
    return recruitments.slice().sort((left, right) => {
        if (left.accepting !== right.accepting) {
            return left.accepting ? -1 : 1;
        }
        if (left.accepting && left.daysLeft !== right.daysLeft) {
            return left.daysLeft - right.daysLeft;
        }
        if (left.deadline !== right.deadline) {
            return left.deadline < right.deadline ? -1 : 1;
        }
        return left.id - right.id;
    });
}

/* ---------- 首页 ---------- */

function homeView() {
    const meta = state.meta || { stats: {}, ai: { mode: 'FALLBACK_ONLY', label: '本地知识库兜底' } };
    const stats = meta.stats || { clubs: state.clubs.length, openRecruitments: 0, applications: 0 };
    const accepting = sortAcceptingFirst(state.recruitments.filter((item) => item.accepting));
    const featured = accepting.slice(0, 6);
    const postersSource = featured.length ? [0, 1, 2].map((index) => featured[index % featured.length]) : [];
    const posterClasses = ['poster--a', 'poster--b', 'poster--c'];
    const postersHtml = postersSource.length
        ? postersSource.map((recruitment, index) => '<article class="poster ' + posterClasses[index] + ' ' + toneByAccent(recruitment.clubAccent) + '">'
            + '<div class="poster-top"><span class="poster-label">RECRUITING</span><span class="chip ' + (recruitment.daysLeft <= 5 ? 'chip-urgent' : 'chip-open') + '">'
            + esc(deadlineLabel(recruitment)) + '</span></div>'
            + renderBadge(recruitment.clubBadge, recruitment.clubAccent, 'badge-lg')
            + '<div><p class="poster-club">' + esc(recruitment.clubName) + '</p><h3 class="poster-title">' + esc(recruitment.title) + '</h3></div>'
            + '<div class="poster-foot"><span>名额 ' + recruitment.quota + ' 人</span><span>' + fmtDate(recruitment.deadline) + ' 截止</span></div>'
            + '</article>').join('')
        : '<article class="poster poster--a tone-amber"><div class="poster-top"><span class="poster-label">COMING SOON</span></div>'
            + '<div><p class="poster-club">星火招新</p><h3 class="poster-title">新一季招新正在筹备中</h3></div>'
            + '<div class="poster-foot"><span>先去社团广场逛逛</span></div></article>';

    const clubPromo = accepting.find((item) => item.clubName === '拾光吉他社') || accepting[0] || null;
    const promoQuestion = '零基础可以加入吉他社吗？';
    const promoAnswer = clubPromo
        ? '「' + clubPromo.clubName + '」的「' + clubPromo.title + '」正在招新：名额 ' + clubPromo.quota + ' 人，' + fmtDate(clubPromo.deadline)
            + ' 截止（还剩 ' + clubPromo.daysLeft + ' 天）。要求：' + truncate(clubPromo.requirements, 56)
        : '目前暂时没有正在招新的岗位，可以先逛逛社团广场，等新一季招新开始。';
    const aiMode = meta.ai || { mode: 'FALLBACK_ONLY', label: '本地知识库兜底' };
    const previewClubs = state.clubs.slice(0, 4);
    const marqueeItems = state.clubs.map((club) => club.name).concat(featured.slice(0, 4).map((item) => item.title), ['招新小助手在线答疑', '把热爱招进同一束光里']);
    const marqueeHtml = marqueeItems.concat(marqueeItems).map((text) => '<span class="marquee-item">' + esc(text) + '</span>').join('');

    return ''
        + '<section class="hero"><div class="container hero-grid">'
        + '<div class="hero-copy"><p class="eyebrow">CAMPUS CLUB FAIR · 招新季进行中</p>'
        + '<h1 class="hero-title">把热爱，<br>招进<span class="hl">同一束光</span>。</h1>'
        + '<p class="hero-lead">星火招新把散落在微信群和海报里的社团招新，收进一个清晰、好用的地方。发现社团、提交报名、查看审核进度，还可以随时问问招新小助手。</p>'
        + '<div class="hero-actions"><a class="btn btn-primary btn-lg" href="#/recruitments">逛逛招新岗位 ' + ICONS.arrow + '</a>'
        + '<a class="btn btn-outline btn-lg" href="#/assistant">' + ICONS.spark + ' 问问小助手</a></div>'
        + '<dl class="hero-stats">'
        + '<div class="stat"><strong>' + stats.openRecruitments + '</strong><span>个岗位正在招新</span></div>'
        + '<div class="stat"><strong>' + stats.clubs + '</strong><span>个学生社团入驻</span></div>'
        + '<div class="stat"><strong>' + stats.applications + '</strong><span>份报名正在流转</span></div>'
        + '</dl></div>'
        + '<div class="hero-stage" aria-hidden="true">' + postersHtml
        + '<span class="hero-sticker">' + esc(aiMode.label) + ' · 7×24 在线</span>'
        + '<span class="hero-doodle">ASK<br>ME</span>'
        + '</div></div></section>'
        + '<div class="marquee" aria-hidden="true"><div class="marquee-track">' + marqueeHtml + '</div></div>'

        + '<section class="section"><div class="container">'
        + '<div class="section-head"><div><p class="eyebrow">OPEN CALLS</p><h2 class="section-title">正在招新，别错过</h2>'
        + '<p class="section-lead">按截止时间从近到远排好了。看到心动的岗位，点「立即报名」，三步就能把喜欢递出去。</p></div>'
        + '<a class="section-link" href="#/recruitments">查看全部 ' + stats.openRecruitments + ' 个可报名岗位 ' + ICONS.arrow + '</a></div>'
        + (featured.length ? '<div class="recruit-grid">' + featured.map(recruitmentCard).join('') + '</div>'
            : emptyState('空', '招新摊位正在布置', '目前暂时没有开放中的岗位，可以先去社团广场认识一下各个社团。', '<a class="btn btn-primary" href="#/clubs">去社团广场</a>'))
        + '</div></section>'

        + '<section class="section"><div class="container">'
        + '<div class="section-head"><div><p class="eyebrow">HOW IT WORKS</p><h2 class="section-title">四步，把心动变成见面</h2>'
        + '<p class="section-lead">不用在群里翻聊天记录，也不用填不完的在线表格。每一步都清清楚楚。</p></div></div>'
        + '<div class="process-grid">'
        + '<article class="step-card reveal tone-coral"><span class="step-num">01</span><h3>发现同频社团</h3><p>按方向筛选社团和岗位，看看他们平时在做什么、招什么样的人、什么时候截止。</p></article>'
        + '<article class="step-card reveal tone-blue"><span class="step-num">02</span><h3>写下报名动机</h3><p>选好岗位后填写手机号、报名动机和相关经历。不用完美，真诚比套路更加分。</p></article>'
        + '<article class="step-card reveal tone-amber"><span class="step-num">03</span><h3>跟踪审核进度</h3><p>在「我的报名」查看待审核、面试中、已录取等状态，社团的每一条备注都会同步给你。</p></article>'
        + '<article class="step-card reveal tone-green"><span class="step-num">04</span><h3>拿不准就问小助手</h3><p>零基础能不能报？哪个岗位快截止了？招新小助手基于真实岗位数据回答，还会附上来源。</p></article>'
        + '</div></div></section>'

        + '<section class="section"><div class="container">'
        + '<div class="ai-promo reveal">'
        + '<div class="ai-promo-copy"><p class="eyebrow">SPARKLINK ASSISTANT</p>'
        + '<h2>招新小助手，<br>让“我想问”变成“我敢报”。</h2>'
        + '<p>它不是只会说套话的机器人：回答前先从数据库里检索社团与岗位信息，再生成有依据的答案。大模型不可用或超时的时候，会自动切换到本地知识库兜底，招新季再忙也能答。</p>'
        + '<ul class="ai-promo-points"><li>只基于真实招新数据</li><li>回答带来源可追溯</li><li>超时 / 失败自动兜底</li><li>无需登录即可提问</li></ul>'
        + '<div class="ai-promo-actions"><button class="btn btn-amber" type="button" data-action="ask-preset" data-question="' + esc(promoQuestion) + '">' + ICONS.spark + ' 问问招新小助手</button>'
        + '<button class="btn btn-outline" type="button" data-action="ask-preset" data-question="最近哪些招新快截止了？">看看最近截止的岗位</button></div></div>'
        + '<div class="ai-promo-stage"><div class="promo-chat">'
        + '<div class="promo-chat-head"><span>招新小助手 · 回答示例</span><span class="chip chip-soft">' + esc(aiMode.label) + '</span></div>'
        + '<div class="promo-bubble is-user">' + esc(promoQuestion) + '</div>'
        + '<div class="promo-bubble is-bot">' + esc(promoAnswer) + '</div>'
        + '<div class="promo-meta"><span class="chip chip-open">来源：岗位数据库</span><span class="chip chip-soft">回答只基于公开招新信息</span></div>'
        + '</div></div></div></div></section>'

        + '<section class="section"><div class="container">'
        + '<div class="section-head"><div><p class="eyebrow">CLUB DIRECTORY</p><h2 class="section-title">先认识一下这些社团</h2>'
        + '<p class="section-lead">从舞台到操场，从实验室到社区课堂，每个社团都有自己的脾气和光。</p></div>'
        + '<a class="section-link" href="#/clubs">查看全部 ' + state.clubs.length + ' 个社团 ' + ICONS.arrow + '</a></div>'
        + '<div class="club-grid">' + previewClubs.map(clubCard).join('') + '</div>'
        + '</div></section>'
        + '';
}

/* ---------- 社团广场 ---------- */

async function renderClubsView(app, seq) {
    await loadCatalogOrFail(app, seq);
    if (seq !== state.routeSeq) {
        return;
    }
    const categories = (state.meta && state.meta.categories) || [];
    const chips = [{ value: 'ALL', label: '全部' }].concat(categories).map((category) => {
        const active = state.clubCategory === category.value;
        return '<button class="filter-chip' + (active ? ' is-active' : '') + '" type="button" data-action="filter-clubs" data-category="'
            + category.value + '" aria-pressed="' + active + '">' + esc(category.label) + '</button>';
    }).join('');
    app.innerHTML = '<div class="page"><div class="container">'
        + '<div class="page-head"><p class="eyebrow">CLUB DIRECTORY</p><h1>社团广场 <span class="count-pill" id="clubs-count"></span></h1>'
        + '<p>从舞台到操场，从实验室到社区课堂，总有一个摊位会让你停下来。点开社团卡片，可以看到它的在招岗位和常规活动时间。</p></div>'
        + '<div class="filter-bar"><div class="chip-group" role="group" aria-label="按方向筛选社团">' + chips + '</div>'
        + '<label class="search-box">' + ICONS.search + '<span class="sr-only">搜索社团</span>'
        + '<input id="club-search" type="search" maxlength="40" placeholder="搜索社团、方向或关键词…" value="' + esc(state.clubQuery) + '" autocomplete="off"></label></div>'
        + '<div id="clubs-grid"></div></div></div>';
    updateClubGrid();
    afterRender();
}

function filteredClubs() {
    const query = state.clubQuery.trim().toLowerCase();
    return state.clubs.filter((club) => {
        if (state.clubCategory !== 'ALL' && club.category !== state.clubCategory) {
            return false;
        }
        if (!query) {
            return true;
        }
        const haystack = [club.name, club.tagline, (club.tags || []).join(' '), club.categoryLabel, club.meetingTime, club.location]
            .join(' ').toLowerCase();
        return query.split(/\s+/).every((token) => haystack.includes(token));
    });
}

function updateClubGrid() {
    const grid = $('#clubs-grid');
    if (!grid) {
        return;
    }
    const list = filteredClubs();
    const count = $('#clubs-count');
    if (count) {
        count.textContent = '共 ' + list.length + ' 个';
    }
    grid.innerHTML = list.length
        ? '<div class="club-grid">' + list.map(clubCard).join('') + '</div>'
        : emptyState('寻', '没找到匹配的社团', '换个关键词试试，或者把筛选切回「全部」看看。', '<button class="btn btn-primary" type="button" data-action="reset-club-filters">重置筛选</button>');
    afterRender();
}

/* ---------- 社团详情 ---------- */

async function renderClubDetailView(app, id, seq) {
    let club;
    try {
        club = await api('/api/clubs/' + encodeURIComponent(id));
    } catch (error) {
        if (seq !== state.routeSeq) {
            return;
        }
        if (error.status === 404) {
            app.innerHTML = notFoundView('这个社团可能已经收摊了，或者链接不太对。去社团广场看看其他社团吧。');
        } else {
            throw error;
        }
        afterRender();
        return;
    }
    if (seq !== state.routeSeq) {
        return;
    }
    state.currentClub = club;
    const recruitments = club.recruitments || [];
    const tags = (club.tags || []).map((tag) => '<span class="tag">#' + esc(tag) + '</span>').join('');
    const jobsHtml = recruitments.length
        ? '<div class="recruit-grid">' + recruitments.map(recruitmentCard).join('') + '</div>'
        : emptyState('候', '这个社团暂时没有开放岗位', '招新计划可能还在筹备中，先去社团广场认识一下其他社团吧。', '<a class="btn btn-primary" href="#/clubs">返回社团广场</a>');
    app.innerHTML = '<div class="page"><div class="container">'
        + '<a class="breadcrumb" href="#/clubs">← 返回社团广场</a>'
        + '<section class="club-hero reveal ' + toneByAccent(club.accent) + '">'
        + '<div><div class="club-hero-top">' + renderBadge(club.badge, club.accent, 'badge-xl')
        + '<div><span class="chip chip-category">' + esc(club.categoryLabel) + '</span>'
        + '<h1>' + esc(club.name) + '</h1><p class="club-hero-tagline">' + esc(club.tagline) + '</p></div></div>'
        + '<p class="club-hero-desc">' + esc(club.description) + '</p>'
        + '<div class="tag-row">' + tags + '</div>'
        + '<div class="hero-actions"><button class="btn btn-primary" type="button" data-action="scroll-to" data-target="club-jobs">查看招新岗位（' + recruitments.length + '）</button>'
        + '<a class="btn btn-ghost" href="#/assistant">问问小助手</a></div></div>'
        + '<aside class="club-hero-side"><dl class="club-meta-list">'
        + '<div><dt>常规活动</dt><dd>' + esc(club.meetingTime) + '</dd></div>'
        + '<div><dt>活动地点</dt><dd>' + esc(club.location) + '</dd></div>'
        + '<div><dt>成立年份</dt><dd>' + esc(club.foundedYear) + ' 年</dd></div>'
        + '<div><dt>招新咨询</dt><dd>' + esc(club.contact) + '</dd></div>'
        + '</dl></aside></section>'
        + '<section class="club-detail-section" id="club-jobs">'
        + '<div class="section-head"><div><p class="eyebrow">OPEN POSITIONS</p><h2 class="section-title">「' + esc(club.name) + '」的招新岗位</h2>'
        + '<p class="section-lead">报名截止日当天仍可提交；截止后岗位会自动停止接收报名。</p></div></div>'
        + jobsHtml + '</section></div></div>';
    afterRender();
}

/* ---------- 招新岗位 ---------- */

async function renderRecruitmentsView(app, seq) {
    await loadCatalogOrFail(app, seq);
    if (seq !== state.routeSeq) {
        return;
    }
    const categories = (state.meta && state.meta.categories) || [];
    const chips = [{ value: 'ALL', label: '全部方向' }].concat(categories).map((category) => {
        const active = state.jobCategory === category.value;
        return '<button class="filter-chip' + (active ? ' is-active' : '') + '" type="button" data-action="filter-jobs" data-category="'
            + category.value + '" aria-pressed="' + active + '">' + esc(category.label) + '</button>';
    }).join('');
    app.innerHTML = '<div class="page"><div class="container">'
        + '<div class="page-head"><p class="eyebrow">OPEN CALLS</p><h1>招新岗位 <span class="count-pill" id="jobs-count"></span></h1>'
        + '<p>所有开放中的招新岗位都在这里。已过截止日的岗位会保留展示，但不再接收报名，方便你了解社团的招新节奏。</p></div>'
        + '<div class="filter-bar"><div class="chip-group" role="group" aria-label="按方向筛选岗位">' + chips + '</div>'
        + '<label class="search-box">' + ICONS.search + '<span class="sr-only">搜索岗位</span>'
        + '<input id="job-search" type="search" maxlength="40" placeholder="搜索岗位、社团或要求…" value="' + esc(state.jobQuery) + '" autocomplete="off"></label></div>'
        + '<div class="list-meta"><span id="jobs-result-text"></span>'
        + '<label class="toggle-check"><input id="jobs-only-open" type="checkbox"' + (state.jobOnlyAccepting ? ' checked' : '') + '> 只看还能报名的岗位</label></div>'
        + '<div id="jobs-grid"></div></div></div>';
    updateJobsGrid();
    afterRender();
}

function filteredRecruitments() {
    const query = state.jobQuery.trim().toLowerCase();
    const list = state.recruitments.filter((item) => {
        if (state.jobCategory !== 'ALL' && item.clubCategory !== state.jobCategory) {
            return false;
        }
        if (state.jobOnlyAccepting && !item.accepting) {
            return false;
        }
        if (!query) {
            return true;
        }
        const haystack = [item.title, item.clubName, item.categoryLabel, item.description, item.requirements].join(' ').toLowerCase();
        return query.split(/\s+/).every((token) => haystack.includes(token));
    });
    return sortAcceptingFirst(list);
}

function updateJobsGrid() {
    const grid = $('#jobs-grid');
    if (!grid) {
        return;
    }
    const list = filteredRecruitments();
    const totalAccepting = list.filter((item) => item.accepting).length;
    const count = $('#jobs-count');
    if (count) {
        count.textContent = '共 ' + list.length + ' 个';
    }
    const resultText = $('#jobs-result-text');
    if (resultText) {
        resultText.textContent = '当前显示 ' + list.length + ' 个岗位，其中 ' + totalAccepting + ' 个可以报名';
    }
    grid.innerHTML = list.length
        ? '<div class="recruit-grid">' + list.map(recruitmentCard).join('') + '</div>'
        : emptyState('寻', '没有符合条件的岗位', '换一个关键词，或者放宽筛选条件再看看。新的招新岗位会随时上线。', '<button class="btn btn-primary" type="button" data-action="reset-job-filters">重置筛选</button>');
    afterRender();
}

/* ---------- 招新小助手 ---------- */

function welcomeAiText() {
    return '你好，我是星火招新小助手。\n我可以帮你查社团岗位、报名截止时间、招新要求，也能告诉你报名后怎么查进度。\n试试点下面的问题，或者直接输入你想问的。';
}

function renderAssistantView(app, query) {
    const aiMode = (state.meta && state.meta.ai) || { mode: 'FALLBACK_ONLY', label: '本地知识库兜底' };
    if (state.aiMessages.length === 0) {
        state.aiMessages.push({ role: 'assistant', text: welcomeAiText(), meta: null, intro: true });
    }
    const isLlm = aiMode.mode === 'LLM_READY';
    const prompts = ['零基础可以加入吉他社吗？', '最近哪些招新快截止了？', '报名流程是怎样的？', '有什么科技创新类社团？'];
    app.innerHTML = '<div class="container assistant-layout">'
        + '<aside class="assistant-aside">'
        + '<p class="eyebrow">SPARKLINK ASSISTANT</p><h1>招新小助手</h1>'
        + '<p>把招新手册装进对话里。回答前先检索社团与岗位数据库，再生成有依据的答案；大模型不可用时自动切换本地知识库。</p>'
        + '<span class="ai-status-pill' + (isLlm ? '' : ' is-fallback') + '"><span class="ai-status-dot" aria-hidden="true"></span>'
        + esc(isLlm ? '大模型在线 · 失败自动兜底' : '本地知识库兜底 · 随时可用') + '</span>'
        + '<div class="aside-block"><h2>你可以问</h2><ul><li>某个社团零基础能不能报</li><li>最近哪些岗位快要截止</li><li>报名流程、审核与撤回规则</li><li>按兴趣方向找社团和岗位</li></ul></div>'
        + '<div class="aside-block"><h2>试试这样问</h2><div class="aside-prompts">'
        + prompts.map((text) => '<button class="aside-prompt" type="button" data-action="ask-preset" data-question="' + esc(text) + '">' + esc(text) + '</button>').join('')
        + '</div></div>'
        + '<div class="aside-block"><h2>回答边界</h2><ul><li>只使用公开的社团与岗位信息</li><li>不会读取你的个人报名记录</li><li>没查到时会说不知道，不编造</li></ul></div>'
        + '</aside>'
        + '<section class="assistant-panel" aria-label="招新小助手对话">'
        + '<div class="ai-panel-head"><div class="ai-panel-title"><span class="ai-orb" aria-hidden="true">' + ICONS.spark + '</span>星火招新小助手</div>'
        + '<span class="ai-panel-note">每条回答都会标注生成方式与来源</span></div>'
        + '<div class="ai-messages" id="ai-messages" aria-live="polite"></div>'
        + '<div class="ai-input-area"><form class="ai-form" id="ai-form" novalidate>'
        + '<label class="sr-only" for="ai-input">输入你的招新问题</label>'
        + '<textarea class="ai-textarea" id="ai-input" name="message" rows="2" maxlength="300" placeholder="例如：零基础可以加入吉他社吗？（Enter 发送，Shift+Enter 换行）"></textarea>'
        + '<button class="btn btn-primary ai-send" id="ai-send" type="submit" aria-label="发送问题" title="发送">' + ICONS.send + '</button></form>'
        + '<div class="ai-input-foot"><span>回答由数据库检索 + 大模型 / 本地知识库生成，请以社团官方答复为准。</span><span id="ai-char-count">0 / 300</span></div></div>'
        + '</section></div>';
    renderAiMessages();
    const question = query ? query.get('q') : null;
    if (question) {
        history.replaceState(null, '', '#/assistant');
        window.setTimeout(() => {
            if (state.activeView === 'assistant') {
                sendAiMessage(question);
            }
        }, 80);
    }
}

function renderAiMessages() {
    const list = $('#ai-messages');
    if (!list) {
        return;
    }
    const lastAssistantIndex = (() => {
        for (let index = state.aiMessages.length - 1; index >= 0; index -= 1) {
            if (state.aiMessages[index].role === 'assistant' && !state.aiMessages[index].intro) {
                return index;
            }
        }
        return -1;
    })();
    const html = state.aiMessages.map((message, index) => aiMessageHtml(message, index === lastAssistantIndex)).join('');
    const typing = state.aiLoading
        ? '<div class="ai-msg is-assistant" id="ai-typing"><span class="ai-avatar" aria-hidden="true">星</span><div class="ai-content"><div class="ai-bubble">'
            + '<span class="ai-typing" aria-label="小助手正在输入"><span></span><span></span><span></span></span></div></div></div>'
        : '';
    list.innerHTML = html + typing;
    list.scrollTop = list.scrollHeight;
    const send = $('#ai-send');
    if (send) {
        send.disabled = state.aiLoading;
    }
}

function aiMessageHtml(message, isLastAssistant) {
    if (message.role === 'user') {
        return '<div class="ai-msg is-user"><span class="ai-avatar" aria-hidden="true">我</span>'
            + '<div class="ai-content"><div class="ai-bubble">' + esc(message.text) + '</div></div></div>';
    }
    const meta = message.meta;
    let metaHtml = '';
    if (message.isError) {
        metaHtml = '<div class="ai-meta"><span class="ai-mode is-error">请求未完成</span></div>';
    } else if (meta) {
        const isLlm = meta.mode === 'LLM';
        const modeChip = '<span class="ai-mode ' + (isLlm ? 'is-llm' : 'is-fallback') + '">'
            + (isLlm ? '大模型生成' : '本地知识库兜底') + ' · ' + Math.max(0, Number(meta.latencyMs || 0)) + ' ms</span>';
        const sources = (meta.sources || []).map((source) => {
            if (source.type === 'RECRUITMENT' && source.recruitmentId) {
                return '<button class="ai-source" type="button" data-action="goto-source" data-type="RECRUITMENT" data-recruitment-id="'
                    + source.recruitmentId + '">来源 · ' + esc(source.label) + '</button>';
            }
            return '<button class="ai-source" type="button" data-action="goto-source" data-type="CLUB" data-club-id="'
                + source.clubId + '">来源 · ' + esc(source.label) + '</button>';
        }).join('');
        metaHtml = '<div class="ai-meta">' + modeChip + sources
            + (meta.fallbackReason ? '<span class="ai-reason">' + esc(meta.fallbackReason) + '</span>' : '')
            + '</div>';
        if (isLastAssistant && Array.isArray(meta.suggestions) && meta.suggestions.length) {
            metaHtml += '<div class="ai-suggestions">' + meta.suggestions.map((suggestion) => '<button class="ai-suggestion" type="button" data-action="ask-preset" data-question="'
                + esc(suggestion) + '">' + esc(suggestion) + '</button>').join('') + '</div>';
        }
    }
    return '<div class="ai-msg is-assistant"><span class="ai-avatar" aria-hidden="true">星</span>'
        + '<div class="ai-content"><div class="ai-bubble">' + esc(message.text) + '</div>' + metaHtml + '</div></div>';
}

async function sendAiMessage(text) {
    const message = String(text || '').trim();
    if (message.length < 2 || message.length > 300) {
        toast('问题需要 2-300 个字符，再多说一点点吧', 'error');
        return;
    }
    if (state.aiLoading) {
        return;
    }
    state.aiMessages.push({ role: 'user', text: message });
    state.aiLoading = true;
    const input = $('#ai-input');
    if (input) {
        input.value = '';
    }
    updateAiCounter();
    renderAiMessages();
    try {
        const result = await api('/api/ai/ask', { method: 'POST', body: { message: message } });
        state.aiMessages.push({ role: 'assistant', text: result.answer, meta: result });
    } catch (error) {
        let errorText = error && error.message ? error.message : '小助手暂时开小差了，请稍后再试。';
        if (error && error.status === 429) {
            errorText = '你问得有点快，稍等一分钟再试吧。';
        }
        state.aiMessages.push({
            role: 'assistant',
            text: errorText + '\n\n也可以先直接浏览「社团广场」和「招新岗位」，或者稍后再回来问我。',
            isError: true
        });
    } finally {
        state.aiLoading = false;
        renderAiMessages();
        if (currentViewName() === 'assistant') {
            const currentInput = $('#ai-input');
            if (currentInput) {
                currentInput.focus();
            }
        }
    }
}

function updateAiCounter() {
    const input = $('#ai-input');
    const counter = $('#ai-char-count');
    if (input && counter) {
        counter.textContent = input.value.length + ' / 300';
    }
}

function goAsk(question) {
    if (state.activeView === 'assistant') {
        if (question) {
            sendAiMessage(question);
        } else {
            const input = $('#ai-input');
            if (input) {
                input.focus();
            }
        }
        return;
    }
    if (question) {
        location.hash = '#/assistant?q=' + encodeURIComponent(question);
    } else {
        location.hash = '#/assistant';
    }
}

/* ---------- 我的报名 ---------- */

function greetingByHour() {
    const hour = new Date().getHours();
    if (hour < 6) {
        return '夜深了';
    }
    if (hour < 12) {
        return '上午好';
    }
    if (hour < 18) {
        return '下午好';
    }
    return '晚上好';
}

async function renderMeView(app, seq) {
    if (!state.user) {
        app.innerHTML = '<div class="gate-wrap"><div class="gate-card"><div class="gate-art" aria-hidden="true">我</div>'
            + '<h1>登录后查看你的报名进度</h1><p>登录学生账号后，可以提交报名、查看「待审核 / 面试中 / 已录取」等状态和社团回复。</p>'
            + '<div class="gate-actions"><button class="btn btn-primary" type="button" data-action="open-auth" data-mode="login">登录 / 注册</button>'
            + '<a class="btn btn-outline" href="#/recruitments">先逛逛岗位</a></div>'
            + '<p class="gate-demo">演示账号：student / Student@123，也可以在登录弹窗里一键登录。</p></div></div>';
        afterRender();
        return;
    }
    if (state.user.role !== 'STUDENT') {
        app.innerHTML = '<div class="gate-wrap"><div class="gate-card"><div class="gate-art" aria-hidden="true">管</div>'
            + '<h1>这里是学生端「我的报名」</h1><p>你当前登录的是社团管理员账号「' + esc(state.user.displayName) + '」。管理员可以在社团工作台查看和审核报名，但不能提交学生报名。</p>'
            + '<div class="gate-actions"><a class="btn btn-primary" href="#/admin">进入社团工作台</a>'
            + '<button class="btn btn-outline" type="button" data-action="switch-demo" data-role="student">切换为学生演示账号</button></div>'
            + '<p class="gate-demo">也可以退出登录后自行切换其他账号。</p></div></div>';
        afterRender();
        return;
    }
    try {
        state.myApplications = await api('/api/applications/mine');
    } catch (error) {
        if (seq !== state.routeSeq) {
            return;
        }
        if (error.status === 401) {
            state.user = null;
            renderHeader();
            await renderMeView(app, ++state.routeSeq);
            return;
        }
        throw error;
    }
    if (seq !== state.routeSeq) {
        return;
    }
    app.innerHTML = meViewHtml();
    afterRender();
}

function meViewHtml() {
    const apps = state.myApplications;
    const pending = apps.filter((item) => item.status === 'PENDING' || item.status === 'INTERVIEW').length;
    const accepted = apps.filter((item) => item.status === 'ACCEPTED').length;
    const closed = apps.filter((item) => item.status === 'REJECTED' || item.status === 'WITHDRAWN').length;
    const listHtml = apps.length
        ? '<div class="app-list">' + apps.map(applicationCard).join('') + '</div>'
        : emptyState('投', '还没有提交过报名', '去招新岗位逛逛，遇到心动的社团就递出你的第一份报名吧。', '<a class="btn btn-primary" href="#/recruitments">逛逛招新岗位</a>');
    return '<div class="container page"><header class="dash-head"><div><p class="eyebrow">MY APPLICATIONS</p>'
        + '<h1>' + esc(state.user.displayName) + '，' + greetingByHour() + '</h1>'
        + '<p>这里是你投递过的所有社团岗位，进度与社团回复都会实时同步。</p></div>'
        + '<a class="btn btn-ghost" href="#/recruitments">继续逛逛岗位 ' + ICONS.arrow + '</a></header>'
        + '<div class="dash-stats">'
        + '<div class="dash-stat"><strong>' + apps.length + '</strong><span>累计投递</span></div>'
        + '<div class="dash-stat"><strong>' + pending + '</strong><span>等待或面试中</span></div>'
        + '<div class="dash-stat"><strong>' + accepted + '</strong><span>已录取</span></div>'
        + '<div class="dash-stat"><strong>' + closed + '</strong><span>未通过或已撤回</span></div>'
        + '</div>' + listHtml + '</div>';
}

function flowSteps(application) {
    switch (application.status) {
        case 'PENDING':
            return [['已提交', 'done'], ['等待审核', 'current'], ['面试 / 结果', 'todo']];
        case 'INTERVIEW':
            return [['已提交', 'done'], ['进入面试', 'done'], ['等待结果', 'current']];
        case 'ACCEPTED':
            return [['已提交', 'done'], ['审核完成', 'done'], ['已录取', 'current']];
        case 'REJECTED':
            return [['已提交', 'done'], ['审核完成', 'done'], ['未通过', 'rejected']];
        default:
            return [['已提交', 'done'], ['已撤回', 'current'], [application.recruitmentAccepting ? '可重新报名' : '岗位已截止', 'todo']];
    }
}

function applicationNote(application) {
    const note = application.reviewNote;
    const status = application.status;
    if (status === 'ACCEPTED') {
        return '<div class="app-note is-accepted"><strong>社团回复 · 已录取</strong>' + esc(note || '社团已经录取你啦，记得留意后续联系与第一次活动安排。') + '</div>';
    }
    if (status === 'REJECTED') {
        return '<div class="app-note is-rejected"><strong>社团回复 · 未通过</strong>' + esc(note || '这次没有通过，不代表你不适合这个方向，可以看看其他社团岗位。') + '</div>';
    }
    if (status === 'WITHDRAWN') {
        return '<div class="app-note is-withdrawn"><strong>报名状态</strong>你已主动撤回这次报名。' + (application.recruitmentAccepting ? '岗位仍在接收报名，可以随时重新提交。' : '该岗位目前已截止，无法重新提交。') + '</div>';
    }
    if (note) {
        return '<div class="app-note"><strong>社团回复</strong>' + esc(note) + '</div>';
    }
    if (status === 'INTERVIEW') {
        return '<div class="app-note"><strong>报名状态</strong>社团已将你标记为「面试中」，请留意手机与社团的后续通知。</div>';
    }
    return '';
}

function applicationCard(application) {
    const steps = flowSteps(application).map((step) => '<div class="flow-step is-' + step[1] + '">' + esc(step[0]) + '</div>').join('');
    const withdrawable = application.status === 'PENDING' || application.status === 'INTERVIEW';
    const canReapply = application.status === 'WITHDRAWN' && application.recruitmentAccepting;
    let actions = '<a class="btn btn-ghost btn-sm" href="#/clubs/' + application.clubId + '">查看社团</a>'
        + '<button class="btn btn-ghost btn-sm" type="button" data-action="open-recruitment" data-id="' + application.recruitmentId + '">岗位详情</button>';
    if (withdrawable) {
        actions += '<button class="btn btn-outline btn-sm" type="button" data-action="withdraw-application" data-id="' + application.id + '">撤回报名</button>';
    }
    if (canReapply) {
        actions += '<button class="btn btn-primary btn-sm" type="button" data-action="reapply" data-id="' + application.id + '">重新提交报名</button>';
    }
    return '<article class="app-card reveal ' + toneByAccent(application.clubAccent) + '">'
        + '<div class="app-top"><div class="app-club">' + renderBadge(application.clubBadge, application.clubAccent, '') + '<div>'
        + '<span class="app-club-name">' + esc(application.clubName) + '</span><h3 class="app-title">' + esc(application.recruitmentTitle) + '</h3></div></div>'
        + '<span class="status-pill ' + statusClass(application.status) + '">' + esc(application.statusLabel) + '</span></div>'
        + '<div class="app-submeta"><span>投递时间：' + fmtDateTime(application.createdAt) + '</span><span>最近更新：' + fmtDateTime(application.updatedAt)
        + '</span><span>报名截止：' + fmtDate(application.deadline) + '</span><span>联系电话：' + esc(application.phone) + '</span></div>'
        + '<div class="app-flow" aria-label="报名进度">' + steps + '</div>'
        + applicationNote(application)
        + '<div class="app-materials"><div class="material-block"><h4>报名动机</h4><p>' + esc(application.motivation) + '</p></div>'
        + '<div class="material-block"><h4>相关经历</h4><p>' + esc(application.experience || '未填写') + '</p></div></div>'
        + '<div class="app-actions">' + actions + '</div></article>';
}

/* ---------- 社团工作台 ---------- */

async function renderAdminView(app, seq) {
    if (!state.user) {
        app.innerHTML = '<div class="gate-wrap"><div class="gate-card"><div class="gate-art" aria-hidden="true">管</div>'
            + '<h1>登录社团管理员账号</h1><p>社团工作台只对社团管理员开放。在这里可以发布本社团的招新岗位、查看报名材料并完成审核。</p>'
            + '<div class="gate-actions"><button class="btn btn-primary" type="button" data-action="open-auth" data-mode="login">登录管理员账号</button>'
            + '<a class="btn btn-outline" href="#/clubs">去社团广场</a></div>'
            + '<p class="gate-demo">演示账号：admin.music / Admin@123（拾光吉他社管理员），可在登录弹窗一键登录。</p></div></div>';
        afterRender();
        return;
    }
    if (state.user.role !== 'CLUB_ADMIN') {
        app.innerHTML = '<div class="gate-wrap"><div class="gate-card"><div class="gate-art" aria-hidden="true">学</div>'
            + '<h1>这里只对社团管理员开放</h1><p>你当前登录的是学生账号「' + esc(state.user.displayName) + '」。学生可以在「我的报名」查看投递进度，不能进入管理后台。</p>'
            + '<div class="gate-actions"><a class="btn btn-primary" href="#/me">回到我的报名</a>'
            + '<button class="btn btn-outline" type="button" data-action="switch-demo" data-role="admin">切换为吉他社管理员</button></div>'
            + '<p class="gate-demo">演示账号：admin.music / Admin@123，只管理拾光吉他社的数据。</p></div></div>';
        afterRender();
        return;
    }
    try {
        await reloadAdminData();
    } catch (error) {
        if (seq !== state.routeSeq) {
            return;
        }
        if (error.status === 401) {
            state.user = null;
            renderHeader();
            await renderAdminView(app, ++state.routeSeq);
            return;
        }
        throw error;
    }
    if (seq !== state.routeSeq) {
        return;
    }
    paintAdmin();
}

async function reloadAdminData() {
    const [recruitments, applications] = await Promise.all([
        api('/api/admin/recruitments'),
        api('/api/admin/applications')
    ]);
    state.adminRecruitments = recruitments;
    state.adminApplications = applications;
}

function paintAdmin() {
    if (state.activeView !== 'admin' || !state.user || state.user.role !== 'CLUB_ADMIN') {
        return;
    }
    const app = $('#app');
    if (!app) {
        return;
    }
    app.innerHTML = adminViewHtml();
    afterRender();
}

function adminViewHtml() {
    const user = state.user;
    const recruitments = state.adminRecruitments;
    const applications = state.adminApplications;
    const acceptingCount = recruitments.filter((item) => item.accepting).length;
    const activeApps = applications.filter((item) => item.status !== 'WITHDRAWN').length;
    const pendingCount = applications.filter((item) => item.status === 'PENDING').length;
    const acceptedCount = applications.filter((item) => item.status === 'ACCEPTED').length;
    const tabApplications = state.adminTab === 'applications';
    const content = tabApplications ? adminApplicationsHtml() : adminRecruitmentsHtml();
    return '<div class="container page">'
        + '<section class="admin-hero"><div><p class="eyebrow">CLUB WORKSPACE</p><h1>社团工作台</h1>'
        + '<p>只展示并管理属于「' + esc(user.clubName) + '」的岗位与报名。其他社团的数据对你不可见，也无法通过修改请求参数访问。</p></div>'
        + '<div class="admin-club-pill">' + renderBadge(user.clubBadge || '社', user.clubAccent || '#FF6B3D', 'badge-sm') + '<span>' + esc(user.clubName) + '</span></div></section>'
        + '<div class="admin-stats">'
        + '<div class="admin-stat tone-green"><span class="admin-stat-icon">招</span><div><strong>' + acceptingCount + '</strong><span>在招岗位</span></div></div>'
        + '<div class="admin-stat tone-blue"><span class="admin-stat-icon">投</span><div><strong>' + activeApps + '</strong><span>有效报名</span></div></div>'
        + '<div class="admin-stat tone-amber"><span class="admin-stat-icon">审</span><div><strong>' + pendingCount + '</strong><span>待审核</span></div></div>'
        + '<div class="admin-stat tone-coral"><span class="admin-stat-icon">录</span><div><strong>' + acceptedCount + '</strong><span>已录取</span></div></div>'
        + '</div>'
        + '<div class="admin-tabs" role="tablist" aria-label="工作台分区">'
        + '<button class="admin-tab' + (tabApplications ? ' is-active' : '') + '" type="button" role="tab" aria-selected="' + tabApplications
        + '" data-action="admin-tab" data-tab="applications">报名审核' + (pendingCount > 0 ? '<span class="tab-count">' + pendingCount + '</span>' : '') + '</button>'
        + '<button class="admin-tab' + (!tabApplications ? ' is-active' : '') + '" type="button" role="tab" aria-selected="' + (!tabApplications)
        + '" data-action="admin-tab" data-tab="recruitments">岗位管理<span class="tab-count">' + recruitments.length + '</span></button>'
        + '</div><div id="admin-content">' + content + '</div></div>';
}

function filteredAdminApplications() {
    return state.adminApplications.filter((application) => {
        if (state.adminRecruitmentFilter !== 'ALL' && String(application.recruitmentId) !== String(state.adminRecruitmentFilter)) {
            return false;
        }
        if (state.adminStatusFilter !== 'ALL' && application.status !== state.adminStatusFilter) {
            return false;
        }
        return true;
    });
}

function adminApplicationsHtml() {
    const all = state.adminApplications;
    const list = filteredAdminApplications();
    const countFor = (status) => status === 'ALL' ? all.length : all.filter((item) => item.status === status).length;
    const labelMap = Object.assign({}, STATUS_LABELS);
    ((state.meta && state.meta.applicationStatuses) || []).forEach((option) => {
        labelMap[option.value] = option.label;
    });
    const statuses = [['ALL', '全部']].concat(STATUS_ORDER.map((status) => [status, labelMap[status] || status]));
    const statusChips = statuses.map(([value, label]) => {
        const active = state.adminStatusFilter === value;
        return '<button class="filter-chip' + (active ? ' is-active' : '') + '" type="button" data-action="admin-filter-status" data-status="' + value
            + '" aria-pressed="' + active + '">' + esc(label) + ' ' + countFor(value) + '</button>';
    }).join('');
    const options = ['<option value="ALL"' + (state.adminRecruitmentFilter === 'ALL' ? ' selected' : '') + '>全部岗位</option>']
        .concat(state.adminRecruitments.map((item) => '<option value="' + item.id + '"' + (String(state.adminRecruitmentFilter) === String(item.id) ? ' selected' : '')
            + '>' + esc(item.title) + '</option>')).join('');
    const cards = list.length
        ? '<div class="review-list">' + list.map(reviewCardHtml).join('') + '</div>'
        : emptyState('筛', '这个筛选条件下没有报名', '换一个状态或岗位筛选看看，或者点「全部」查看所有报名。', '<button class="btn btn-primary" type="button" data-action="admin-reset-filters">查看全部报名</button>');
    return '<div class="admin-toolbar"><div class="admin-toolbar-left chip-group" role="group" aria-label="按审核状态筛选">' + statusChips + '</div>'
        + '<label class="sr-only" for="admin-recruitment-filter">按岗位筛选</label>'
        + '<select class="select-input" id="admin-recruitment-filter">' + options + '</select></div>' + cards;
}

function reviewCardHtml(application) {
    const actionable = application.status === 'PENDING' || application.status === 'INTERVIEW';
    const notePreview = application.reviewNote
        ? '审核备注：' + application.reviewNote
        : (actionable ? '联系电话：' + application.phone + ' · 点击查看完整材料' : '暂无审核备注');
    return '<article class="review-card reveal">'
        + '<div class="review-head"><div class="review-person"><span class="avatar-circle" aria-hidden="true">' + esc(initialOf(application.applicantName))
        + '</span><div><h3>' + esc(application.applicantName) + ' <small>@' + esc(application.applicantUsername) + '</small></h3>'
        + '<p>' + esc(application.recruitmentTitle) + ' · 更新于 ' + fmtDateTime(application.updatedAt) + '</p></div></div>'
        + '<span class="status-pill ' + statusClass(application.status) + '">' + esc(application.statusLabel) + '</span></div>'
        + '<p class="review-quote">' + esc(application.motivation) + '</p>'
        + '<div class="review-foot"><span class="review-note-preview">' + esc(notePreview) + '</span>'
        + '<button class="btn btn-sm ' + (actionable ? 'btn-primary' : 'btn-ghost') + '" type="button" data-action="open-review" data-id="' + application.id + '">'
        + (actionable ? '查看并审核' : '查看材料') + '</button></div></article>';
}

function adminRecruitmentsHtml() {
    const list = state.adminRecruitments;
    const header = '<div class="admin-toolbar"><div class="admin-toolbar-left"><span class="muted small">共 ' + list.length
        + ' 个岗位 · 已有报名的岗位可以关闭但不能删除</span></div>'
        + '<button class="btn btn-primary btn-sm" type="button" data-action="open-recruit-form">' + ICONS.plus + ' 发布新岗位</button></div>';
    if (!list.length) {
        return header + emptyState('岗', '还没有发布招新岗位', '写清岗位介绍、招新要求和截止日期，学生就能在招新岗位页看到并报名。',
            '<button class="btn btn-primary" type="button" data-action="open-recruit-form">' + ICONS.plus + ' 发布第一个岗位</button>');
    }
    return header + '<div class="admin-recruit-list">' + list.map(adminRecruitCardHtml).join('') + '</div>';
}

function adminRecruitCardHtml(recruitment) {
    let statusChip;
    if (recruitment.status === 'CLOSED') {
        statusChip = '<span class="chip chip-muted">已关闭</span>';
    } else if (recruitment.accepting) {
        statusChip = '<span class="chip chip-open">开放中 · ' + esc(deadlineLabel(recruitment)) + '</span>';
    } else {
        statusChip = '<span class="chip chip-muted">已过截止日</span>';
    }
    const toggleTarget = recruitment.status === 'OPEN' ? 'CLOSED' : 'OPEN';
    const toggleLabel = recruitment.status === 'OPEN' ? '关闭岗位' : '重新开放';
    const progressValue = Math.min(recruitment.acceptedCount, recruitment.quota);
    const deleteButton = recruitment.applicationCount > 0
        ? '<button class="btn btn-sm btn-ghost" type="button" disabled title="已有报名记录，无法删除，可选择关闭岗位">删除</button>'
        : '<button class="btn btn-sm btn-ghost" type="button" data-action="delete-recruitment" data-id="' + recruitment.id + '">删除</button>';
    return '<article class="recruit-admin-card reveal">'
        + '<div class="admin-card-head"><div><h3>' + esc(recruitment.title) + '</h3>'
        + '<span class="admin-card-sub">截止 ' + fmtDate(recruitment.deadline) + ' · 名额 ' + recruitment.quota + ' 人</span></div>'
        + '<div class="admin-card-chips">' + statusChip + '</div></div>'
        + '<p class="admin-card-desc">' + esc(recruitment.description) + '</p>'
        + '<div class="progress-row"><span>录取进度 ' + recruitment.acceptedCount + ' / ' + recruitment.quota + '</span>'
        + '<progress max="' + recruitment.quota + '" value="' + progressValue + '" aria-label="已录取人数与名额"></progress>'
        + '<span>报名 ' + recruitment.applicationCount + ' · 待审 ' + recruitment.pendingCount + ' · 面试 ' + recruitment.interviewCount + ' · 未通过 '
        + recruitment.rejectedCount + ' · 撤回 ' + recruitment.withdrawnCount + '</span></div>'
        + '<div class="admin-card-actions"><button class="btn btn-sm btn-ghost" type="button" data-action="open-recruit-form" data-id="' + recruitment.id + '">编辑岗位</button>'
        + '<button class="btn btn-sm btn-outline" type="button" data-action="toggle-recruitment" data-id="' + recruitment.id + '" data-status="' + toggleTarget + '">'
        + toggleLabel + '</button>' + deleteButton + '</div></article>';
}

/* ---------- 登录 / 注册 ---------- */

function authFooter(mode) {
    if (mode === 'register') {
        return '<button class="btn btn-ghost" type="button" data-action="close-modal">取消</button>'
            + '<button class="btn btn-primary" type="submit" form="register-form" id="register-submit">注册并登录</button>';
    }
    return '<button class="btn btn-ghost" type="button" data-action="close-modal">取消</button>'
        + '<button class="btn btn-primary" type="submit" form="login-form" id="login-submit">登录</button>';
}

function openAuthModal(mode = 'login') {
    state.authMode = mode === 'register' ? 'register' : 'login';
    const isLogin = state.authMode === 'login';
    const body = '<div class="auth-tabs" role="tablist" aria-label="登录或注册">'
        + '<button class="auth-tab' + (isLogin ? ' is-active' : '') + '" type="button" role="tab" aria-selected="' + isLogin + '" data-action="auth-tab" data-mode="login">登录</button>'
        + '<button class="auth-tab' + (!isLogin ? ' is-active' : '') + '" type="button" role="tab" aria-selected="' + (!isLogin) + '" data-action="auth-tab" data-mode="register">注册学生账号</button></div>'
        + '<div id="auth-panel-login"' + (isLogin ? '' : ' hidden') + '>'
        + '<div class="demo-box"><p class="demo-box-title">课程演示账号 · 点一下直接登录</p><div class="demo-actions">'
        + '<button class="demo-btn" type="button" data-action="demo-login" data-username="student" data-password="Student@123">学生演示账号<small>student / Student@123</small></button>'
        + '<button class="demo-btn" type="button" data-action="demo-login" data-username="admin.music" data-password="Admin@123">吉他社管理员<small>admin.music / Admin@123</small></button>'
        + '</div></div>'
        + '<form id="login-form" class="form-grid" novalidate><p class="form-error" id="login-error" role="alert" hidden></p>'
        + '<div class="field"><label class="field-label" for="login-username">用户名</label>'
        + '<input class="input" id="login-username" name="username" autocomplete="username" maxlength="40" placeholder="请输入用户名"></div>'
        + '<div class="field"><label class="field-label" for="login-password">密码</label>'
        + '<input class="input" id="login-password" name="password" type="password" autocomplete="current-password" maxlength="64" placeholder="请输入密码"></div></form></div>'
        + '<div id="auth-panel-register"' + (isLogin ? ' hidden' : '') + '>'
        + '<form id="register-form" class="form-grid" novalidate><p class="form-error" id="register-error" role="alert" hidden></p>'
        + '<div class="form-row-2"><div class="field"><label class="field-label" for="reg-username">用户名</label>'
        + '<input class="input" id="reg-username" name="username" autocomplete="username" maxlength="20" placeholder="4-20 位字母/数字/下划线">'
        + '<p class="field-error" data-error-for="username" hidden></p></div>'
        + '<div class="field"><label class="field-label" for="reg-name">显示名</label>'
        + '<input class="input" id="reg-name" name="displayName" autocomplete="name" maxlength="20" placeholder="社团里怎么称呼你">'
        + '<p class="field-error" data-error-for="displayName" hidden></p></div></div>'
        + '<div class="field"><label class="field-label" for="reg-email">邮箱</label>'
        + '<input class="input" id="reg-email" name="email" type="email" autocomplete="email" maxlength="120" placeholder="name@example.com">'
        + '<p class="field-error" data-error-for="email" hidden></p></div>'
        + '<div class="form-row-2"><div class="field"><label class="field-label" for="reg-password">密码</label>'
        + '<input class="input" id="reg-password" name="password" type="password" autocomplete="new-password" maxlength="64" placeholder="8-64 位，含字母和数字">'
        + '<p class="field-error" data-error-for="password" hidden></p></div>'
        + '<div class="field"><label class="field-label" for="reg-confirm">确认密码</label>'
        + '<input class="input" id="reg-confirm" name="confirmPassword" type="password" autocomplete="new-password" maxlength="64" placeholder="再输入一次">'
        + '<p class="field-error" data-error-for="confirmPassword" hidden></p></div></div>'
        + '<p class="auth-footnote">注册即获得学生账号，可以提交报名、查看进度；社团管理员账号由平台统一分配。</p></form></div>';
    openModal({
        type: 'auth',
        kicker: 'WELCOME TO SPARKLINK',
        title: '登录星火招新',
        subtitle: '登录后可以提交报名、查看审核进度，社团管理员还能进入工作台。',
        body: body,
        foot: authFooter(state.authMode),
        onMount: () => {
            const first = $(state.authMode === 'login' ? '#login-username' : '#reg-username');
            if (first) {
                first.focus();
            }
        },
        noAutoFocus: true
    });
}

function switchAuthTab(mode) {
    state.authMode = mode === 'register' ? 'register' : 'login';
    const isLogin = state.authMode === 'login';
    $$('.auth-tab').forEach((tab) => {
        const active = tab.dataset.mode === state.authMode;
        tab.classList.toggle('is-active', active);
        tab.setAttribute('aria-selected', String(active));
    });
    const loginPanel = $('#auth-panel-login');
    const registerPanel = $('#auth-panel-register');
    if (loginPanel) {
        loginPanel.hidden = !isLogin;
    }
    if (registerPanel) {
        registerPanel.hidden = isLogin;
    }
    const foot = $('#modal-foot');
    if (foot) {
        foot.innerHTML = authFooter(state.authMode);
    }
    const first = $(isLogin ? '#login-username' : '#reg-username');
    if (first) {
        first.focus();
    }
}

async function finishAuth(user, greeting) {
    const pending = state.pendingAuthAction;
    state.pendingAuthAction = null;
    try {
        await refreshCsrf();
    } catch (error) {
        // 登录已完成，令牌刷新失败不阻断后续操作
    }
    state.user = user;
    state.myApplications = [];
    state.adminRecruitments = [];
    state.adminApplications = [];
    state.adminTab = 'applications';
    state.adminStatusFilter = 'ALL';
    state.adminRecruitmentFilter = 'ALL';
    closeMobileMenu();
    closeModal();
    renderHeader();
    toast(greeting || ('欢迎回来，' + user.displayName), 'success');
    const view = currentViewName();
    if (typeof pending === 'function') {
        pending();
        return;
    }
    if (view === 'me' || view === 'admin') {
        await handleRoute();
    }
}

async function handleLoginSubmit(form) {
    clearFormErrors(form);
    const username = form.elements.username.value.trim();
    const password = form.elements.password.value;
    if (!username) {
        showFormError(form, '请输入用户名');
        form.elements.username.focus();
        return;
    }
    if (!password) {
        showFormError(form, '请输入密码');
        form.elements.password.focus();
        return;
    }
    const button = $('#login-submit');
    setBusy(button, true, '登录中…');
    try {
        const user = await api('/api/auth/login', { method: 'POST', body: new URLSearchParams({ username: username, password: password }) });
        await finishAuth(user);
    } catch (error) {
        showFormError(form, error.message || '登录失败，请稍后重试');
        setBusy(button, false);
    }
}

async function demoLogin(button) {
    const username = button.dataset.username;
    const password = button.dataset.password;
    if (!username || !password) {
        return;
    }
    const modal = button.closest('.modal-dialog');
    const errorBox = modal ? $('#login-error', modal) : null;
    if (errorBox) {
        errorBox.hidden = true;
    }
    setBusy(button, true, '正在登录…');
    try {
        const user = await api('/api/auth/login', { method: 'POST', body: new URLSearchParams({ username: username, password: password }) });
        await finishAuth(user);
    } catch (error) {
        if (errorBox) {
            errorBox.textContent = error.message || '演示账号登录失败，请稍后重试';
            errorBox.hidden = false;
        }
        setBusy(button, false);
    }
}

async function handleRegisterSubmit(form) {
    clearFormErrors(form);
    const username = form.elements.username.value.trim();
    const displayName = form.elements.displayName.value.trim();
    const email = form.elements.email.value.trim();
    const password = form.elements.password.value;
    const confirmPassword = form.elements.confirmPassword.value;
    let valid = true;
    if (!/^[A-Za-z0-9_.]{4,20}$/.test(username)) {
        setFieldError(form, 'username', '用户名需为 4-20 位字母、数字、下划线或点');
        valid = false;
    }
    if (displayName.length < 2 || displayName.length > 20) {
        setFieldError(form, 'displayName', '显示名需为 2-20 个字符');
        valid = false;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
        setFieldError(form, 'email', '请输入正确的邮箱地址');
        valid = false;
    }
    if (!/^(?=.*[A-Za-z])(?=.*\d).{8,64}$/.test(password)) {
        setFieldError(form, 'password', '密码需为 8-64 位且同时包含字母和数字');
        valid = false;
    }
    if (confirmPassword !== password) {
        setFieldError(form, 'confirmPassword', '两次输入的密码不一致');
        valid = false;
    }
    if (!valid) {
        return;
    }
    const button = $('#register-submit');
    setBusy(button, true, '注册中…');
    try {
        await api('/api/auth/register', { method: 'POST', body: { username: username, displayName: displayName, email: email, password: password } });
        const user = await api('/api/auth/login', { method: 'POST', body: new URLSearchParams({ username: username, password: password }) });
        await finishAuth(user, '注册成功，欢迎加入星火招新，' + user.displayName);
    } catch (error) {
        if (error.fieldErrors) {
            applyServerFieldErrors(form, error.fieldErrors);
        }
        showFormError(form, error.message || '注册失败，请稍后重试');
        setBusy(button, false);
    }
}

async function handleLogout(button) {
    setBusy(button, true, '退出中…');
    try {
        await api('/api/auth/logout', { method: 'POST' });
    } catch (error) {
        if (error.status !== 401) {
            toast(error.message || '退出登录失败，请稍后重试', 'error');
            setBusy(button, false);
            return;
        }
    }
    closeMobileMenu();
    state.user = null;
    state.myApplications = [];
    state.adminRecruitments = [];
    state.adminApplications = [];
    state.adminTab = 'applications';
    state.adminStatusFilter = 'ALL';
    state.adminRecruitmentFilter = 'ALL';
    closeModal();
    try {
        await refreshCsrf();
    } catch (error) {
        // 忽略刷新失败
    }
    renderHeader();
    toast('已退出登录', 'info');
    const view = currentViewName();
    if (view === 'me' || view === 'admin') {
        await handleRoute();
    }
}

async function switchDemo(role) {
    try {
        if (state.user) {
            try {
                await api('/api/auth/logout', { method: 'POST' });
            } catch (error) {
                // 忽略退出失败
            }
        }
        state.user = null;
        try {
            await refreshCsrf();
        } catch (error) {
            // 忽略刷新失败
        }
        const credentials = role === 'admin' ? ['admin.music', 'Admin@123'] : ['student', 'Student@123'];
        const user = await api('/api/auth/login', {
            method: 'POST',
            body: new URLSearchParams({ username: credentials[0], password: credentials[1] })
        });
        await refreshCsrf();
        state.user = user;
        state.myApplications = [];
        state.adminRecruitments = [];
        state.adminApplications = [];
        state.adminTab = 'applications';
        state.adminStatusFilter = 'ALL';
        state.adminRecruitmentFilter = 'ALL';
        renderHeader();
        toast('已切换到' + (role === 'admin' ? '社团管理员' : '学生') + '演示账号：' + user.displayName, 'success');
        await handleRoute();
    } catch (error) {
        toast(error.message || '切换演示账号失败，请稍后重试', 'error');
    }
}

/* ---------- 岗位详情与报名弹窗 ---------- */

async function openRecruitmentModal(recruitmentId) {
    const id = Number(recruitmentId);
    let recruitment = state.recruitments.find((item) => item.id === id) || null;
    if (!recruitment && state.currentClub && state.currentClub.recruitments) {
        recruitment = state.currentClub.recruitments.find((item) => item.id === id) || null;
    }
    if (!recruitment) {
        try {
            recruitment = await api('/api/recruitments/' + id);
            if (!state.recruitments.some((item) => item.id === recruitment.id)) {
                state.recruitments.push(recruitment);
            }
        } catch (error) {
            toast(error.status === 404 ? '这个岗位已经不存在了' : (error.message || '岗位信息加载失败'), 'error');
            return;
        }
    }
    const accepting = Boolean(recruitment.accepting);
    const body = '<div class="summary-box">' + renderBadge(recruitment.clubBadge, recruitment.clubAccent, '')
        + '<div><p>' + esc(recruitment.clubName) + ' · ' + esc(recruitment.categoryLabel) + '</p><h3>' + esc(recruitment.title) + '</h3></div></div>'
        + '<dl class="review-detail-grid">'
        + '<div class="detail-item"><dt>计划名额</dt><dd>' + recruitment.quota + ' 人</dd></div>'
        + '<div class="detail-item"><dt>报名截止</dt><dd>' + fmtDate(recruitment.deadline) + '（' + esc(deadlineLabel(recruitment)) + '）</dd></div>'
        + '<div class="detail-item"><dt>岗位状态</dt><dd>' + esc(accepting ? '开放报名中' : (recruitment.status === 'CLOSED' ? '已关闭' : '已过截止日')) + '</dd></div>'
        + '<div class="detail-item"><dt>所属方向</dt><dd>' + esc(recruitment.categoryLabel) + '</dd></div></dl>'
        + '<div class="detail-block"><h4>岗位介绍</h4><p>' + esc(recruitment.description) + '</p></div>'
        + '<div class="detail-block"><h4>招新要求</h4><p>' + esc(recruitment.requirements) + '</p></div>';
    const foot = '<button class="btn btn-ghost" type="button" data-action="close-modal">关掉</button>'
        + (accepting
            ? '<button class="btn btn-primary" type="button" data-action="apply" data-id="' + recruitment.id + '">立即报名 ' + ICONS.arrow + '</button>'
            : '<button class="btn btn-ghost" type="button" disabled>' + esc(recruitment.status === 'CLOSED' ? '岗位已关闭' : '报名已截止') + '</button>');
    openModal({
        type: 'recruitment',
        kicker: 'OPEN POSITION',
        title: '岗位详情',
        subtitle: '看清楚要求再报名，通过率会更高。',
        body: body,
        foot: foot,
        size: 'lg'
    });
}

function openApplyModal(recruitmentId, existingApplication) {
    state.currentApplyId = existingApplication ? existingApplication.recruitmentId : Number(recruitmentId);
    const id = Number(recruitmentId);
    const recruitment = state.recruitments.find((item) => item.id === id) || null;
    const accepting = recruitment ? Boolean(recruitment.accepting) : Boolean(existingApplication && existingApplication.recruitmentAccepting);
    const title = recruitment ? recruitment.title : (existingApplication ? existingApplication.recruitmentTitle : '');
    const clubName = recruitment ? recruitment.clubName : (existingApplication ? existingApplication.clubName : '');
    const badge = recruitment ? recruitment.clubBadge : (existingApplication ? existingApplication.clubBadge : '社');
    const accent = recruitment ? recruitment.clubAccent : (existingApplication ? existingApplication.clubAccent : '#FF6B3D');
    if (!title) {
        toast('岗位信息已更新，请刷新页面后重试', 'error');
        return;
    }
    if (!state.user) {
        state.pendingAuthAction = () => openApplyModal(recruitmentId, existingApplication);
        openAuthModal('login');
        return;
    }
    if (state.user.role !== 'STUDENT') {
        toast('社团管理员账号不能提交报名，请切换学生账号', 'error');
        return;
    }
    if (!accepting) {
        toast('这个岗位已经截止或关闭啦，看看其他岗位吧', 'error');
        return;
    }
    const resubmit = existingApplication && existingApplication.status === 'WITHDRAWN';
    const motivation = existingApplication ? existingApplication.motivation || '' : '';
    const experience = existingApplication ? existingApplication.experience || '' : '';
    const phone = existingApplication ? existingApplication.phone || '' : '';
    const deadlineLine = existingApplication
        ? '报名截止：' + fmtDate(existingApplication.deadline)
        : '报名截止：' + fmtDate(recruitment.deadline) + '（' + deadlineLabel(recruitment) + '）';
    const body = '<form id="apply-form" class="form-grid" novalidate>'
        + '<div class="summary-box">' + renderBadge(badge, accent, '') + '<div><p>' + esc(clubName) + ' · ' + esc(deadlineLine)
        + '</p><h3>' + esc(title) + '</h3></div></div>'
        + '<p class="form-error" id="apply-error" role="alert" hidden></p>'
        + '<div class="field"><label class="field-label" for="apply-phone">手机号 <span class="req">*</span></label>'
        + '<input class="input" id="apply-phone" name="phone" type="tel" inputmode="numeric" maxlength="11" autocomplete="tel" placeholder="11 位手机号，方便社团联系你" value="' + esc(phone) + '">'
        + '<p class="field-error" data-error-for="phone" hidden></p></div>'
        + '<div class="field"><label class="field-label" for="apply-motivation">报名动机 <span class="req">*</span>'
        + '<small><span id="motivation-count">' + motivation.length + '/500</span></small></label>'
        + '<textarea class="textarea" id="apply-motivation" name="motivation" maxlength="500" data-count="motivation-count" data-max="500" '
        + 'placeholder="为什么想加入这个岗位？你期待在这里收获什么？（10-500 字）">' + esc(motivation) + '</textarea>'
        + '<p class="field-error" data-error-for="motivation" hidden></p></div>'
        + '<div class="field"><label class="field-label" for="apply-experience">相关经历 <small>选填</small>'
        + '<small><span id="experience-count">' + experience.length + '/300</span></small></label>'
        + '<textarea class="textarea" id="apply-experience" name="experience" maxlength="300" data-count="experience-count" data-max="300" '
        + 'placeholder="有没有相关经历、作品或技能？没有也没关系，真诚最重要。（选填，≤300 字）">' + esc(experience) + '</textarea>'
        + '<p class="field-error" data-error-for="experience" hidden></p></div></form>';
    const foot = '<button class="btn btn-ghost" type="button" data-action="close-modal">再想想</button>'
        + '<button class="btn btn-primary" type="submit" form="apply-form" id="apply-submit">' + (resubmit ? '重新提交报名' : '提交报名') + '</button>';
    openModal({
        type: 'apply',
        kicker: resubmit ? 'RESUBMIT APPLICATION' : 'APPLY NOW',
        title: resubmit ? '重新提交报名' : '提交报名',
        subtitle: '提交后社团管理员会看到你的材料，审核进度会同步到「我的报名」。',
        body: body,
        foot: foot,
        size: 'lg',
        onMount: () => {
            const input = $('#apply-phone');
            if (input) {
                input.focus();
            }
        },
        noAutoFocus: true
    });
}

async function handleApplySubmit(form) {
    clearFormErrors(form);
    const phone = form.elements.phone.value.trim();
    const motivation = form.elements.motivation.value.trim();
    const experience = form.elements.experience.value.trim();
    let valid = true;
    if (!/^1[3-9]\d{9}$/.test(phone)) {
        setFieldError(form, 'phone', '请输入正确的 11 位手机号');
        valid = false;
    }
    if (motivation.length < 10 || motivation.length > 500) {
        setFieldError(form, 'motivation', '报名动机需为 10-500 个字符，多写一点会让社团更了解你');
        valid = false;
    }
    if (experience.length > 300) {
        setFieldError(form, 'experience', '相关经历不能超过 300 个字符');
        valid = false;
    }
    if (!valid) {
        return;
    }
    const recruitmentId = state.currentApplyId || null;
    if (!recruitmentId) {
        showFormError(form, '没有找到岗位信息，请关闭弹窗后重新进入');
        return;
    }
    const button = $('#apply-submit');
    setBusy(button, true, '提交中…');
    try {
        await api('/api/applications', {
            method: 'POST',
            body: { recruitmentId: recruitmentId, phone: phone, motivation: motivation, experience: experience }
        });
        closeModal();
        invalidateCatalog();
        toast('报名已提交，可以在「我的报名」查看进度', 'success');
        if (currentViewName() === 'me') {
            await handleRoute();
        } else {
            location.hash = '#/me';
        }
    } catch (error) {
        if (error.fieldErrors) {
            applyServerFieldErrors(form, error.fieldErrors);
        }
        showFormError(form, error.message || '提交失败，请稍后重试');
        setBusy(button, false);
    }
}

/* ---------- 撤回与确认 ---------- */

function openConfirmModal(options) {
    openModal({
        type: 'confirm',
        size: 'sm',
        kicker: 'PLEASE CONFIRM',
        title: options.title,
        body: '<p class="confirm-text">' + esc(options.message || '') + '</p>',
        foot: '<button class="btn btn-ghost" type="button" data-action="close-modal">取消</button>'
            + '<button class="btn ' + (options.confirmClass || 'btn-primary') + '" type="button" data-action="confirm-ok" id="confirm-ok">'
            + esc(options.confirmText || '确认') + '</button>',
        onConfirm: options.onConfirm
    });
}

async function handleConfirmOk(button) {
    const handler = state.confirmHandler;
    if (typeof handler !== 'function') {
        closeModal();
        return;
    }
    setBusy(button, true, '处理中…');
    try {
        await handler();
        if (state.modalOpen) {
            closeModal();
        }
    } catch (error) {
        toast(error.message || '操作失败，请稍后重试', 'error');
        setBusy(button, false);
    }
}

function askWithdraw(applicationId) {
    const application = state.myApplications.find((item) => item.id === Number(applicationId));
    if (!application) {
        return;
    }
    openConfirmModal({
        title: '确认撤回这条报名？',
        message: '撤回后，你在「' + application.clubName + ' · ' + application.recruitmentTitle + '」的报名将变为「已撤回」。如果岗位还没截止，之后可以重新填写并重新提交。',
        confirmText: '确认撤回',
        confirmClass: 'btn-primary',
        onConfirm: async () => {
            await api('/api/applications/' + application.id + '/withdraw', { method: 'POST' });
            closeModal();
            toast('报名已撤回，岗位未截止时可以重新提交', 'success');
            await handleRoute();
        }
    });
}

/* ---------- 管理员：审核 ---------- */

function openReviewModal(applicationId) {
    state.modalApplicationId = Number(applicationId);
    const application = state.adminApplications.find((item) => item.id === Number(applicationId));
    if (!application) {
        return;
    }
    const recruitment = state.adminRecruitments.find((item) => item.id === application.recruitmentId) || null;
    const actionable = application.status === 'PENDING' || application.status === 'INTERVIEW';
    const quotaFull = Boolean(recruitment && recruitment.acceptedCount >= recruitment.quota);
    const options = application.status === 'PENDING'
        ? [['INTERVIEW', '安排面试'], ['ACCEPTED', '录取'], ['REJECTED', '未通过']]
        : [['ACCEPTED', '录取'], ['REJECTED', '未通过']];
    const optionsHtml = options.map(([value, label]) => {
        const disabled = value === 'ACCEPTED' && quotaFull;
        return '<label class="radio-card"><input type="radio" name="reviewStatus" value="' + value + '"' + (disabled ? ' disabled' : '') + '>'
            + '<span>' + esc(label) + '</span></label>';
    }).join('');
    let body = '<div class="review-detail-grid">'
        + '<div class="detail-item"><dt>申请人</dt><dd>' + esc(application.applicantName) + '（@' + esc(application.applicantUsername) + '）</dd></div>'
        + '<div class="detail-item"><dt>联系电话</dt><dd>' + esc(application.phone) + '</dd></div>'
        + '<div class="detail-item"><dt>邮箱</dt><dd>' + esc(application.applicantEmail) + '</dd></div>'
        + '<div class="detail-item"><dt>当前状态</dt><dd><span class="status-pill ' + statusClass(application.status) + '">' + esc(application.statusLabel) + '</span></dd></div>'
        + '</div>'
        + '<div class="detail-block"><h4>报名岗位</h4><p>' + esc(application.recruitmentTitle) + ' · 投递于 ' + fmtDateTime(application.createdAt) + '</p></div>'
        + '<div class="detail-block"><h4>报名动机</h4><p>' + esc(application.motivation) + '</p></div>'
        + '<div class="detail-block"><h4>相关经历</h4><p>' + esc(application.experience || '未填写') + '</p></div>';
    if (application.reviewNote && !actionable) {
        body += '<div class="detail-block"><h4>审核备注</h4><p>' + esc(application.reviewNote) + '</p></div>';
    }
    if (actionable) {
        body += '<p class="quota-alert"' + (quotaFull ? '' : ' hidden') + ' id="quota-alert">这个岗位名额已满（' + (recruitment ? recruitment.acceptedCount + ' / ' + recruitment.quota : '')
            + '），无法再录取新的报名，可以安排面试或标记未通过。</p>'
            + '<form id="review-form" class="form-grid" novalidate>'
            + '<div class="field"><span class="field-label">审核结果 <span class="req">*</span></span>'
            + '<div class="radio-cards' + (options.length === 2 ? ' is-two' : '') + '" role="radiogroup" aria-label="审核结果">' + optionsHtml + '</div>'
            + '<p class="field-error" data-error-for="reviewStatus" hidden></p></div>'
            + '<div class="field"><label class="field-label" for="review-note">给学生的备注 <small><span id="review-note-count">'
            + (application.reviewNote ? application.reviewNote.length : 0) + '/300</span></small></label>'
            + '<textarea class="textarea" id="review-note" name="note" maxlength="300" data-count="review-note-count" data-max="300" '
            + 'placeholder="写下面试时间地点，或一句鼓励的话，学生会直接在「我的报名」看到。">' + esc(application.reviewNote || '') + '</textarea>'
            + '<div class="quick-notes"><button class="quick-note" type="button" data-action="quick-note" data-text="欢迎加入，记得参加第一次例会，具体安排我会再联系你。">录取欢迎语</button>'
            + '<button class="quick-note" type="button" data-action="quick-note" data-text="材料很用心，期待面试和你聊聊，请留意后续通知。">面试邀请语</button>'
            + '<button class="quick-note" type="button" data-action="quick-note" data-text="本期名额有限，很感谢你的喜欢，欢迎关注我们下一次招新。">未通过委婉语</button></div>'
            + '<p class="field-error" data-error-for="note" hidden></p></div>'
            + '<p class="modal-inline-error" id="review-error" role="alert" hidden></p></form>';
    }
    const foot = '<button class="btn btn-ghost" type="button" data-action="close-modal">关闭</button>'
        + (actionable ? '<button class="btn btn-primary" type="submit" form="review-form" id="review-submit">保存审核结果</button>' : '');
    openModal({
        type: 'review',
        size: 'lg',
        kicker: 'APPLICATION REVIEW',
        title: '审核报名材料',
        subtitle: actionable ? '选一个下一步状态并写备注，保存后学生端会立刻同步。' : '这条报名已进入终态，仅可查看，不能再修改审核结果。',
        body: body,
        foot: foot
    });
}

async function handleReviewSubmit(form) {
    clearFormErrors(form);
    const selected = form.querySelector('input[name="reviewStatus"]:checked');
    if (!selected) {
        setFieldError(form, 'reviewStatus', '请选择一个审核结果');
        return;
    }
    const note = form.elements.note.value.trim();
    if (note.length > 300) {
        setFieldError(form, 'note', '审核备注不能超过 300 个字符');
        return;
    }
    const applicationId = state.modalApplicationId;
    if (!applicationId) {
        showFormError(form, '没有找到报名记录，请关闭弹窗后重试');
        return;
    }
    const button = $('#review-submit');
    setBusy(button, true, '保存中…');
    try {
        await api('/api/admin/applications/' + applicationId + '/status', {
            method: 'PATCH',
            body: { status: selected.value, note: note }
        });
        closeModal();
        invalidateCatalog();
        toast('审核结果已保存，学生端同步可见', 'success');
        await reloadAdminData();
        paintAdmin();
        ensureCatalog().catch(() => {});
    } catch (error) {
        if (error.fieldErrors) {
            applyServerFieldErrors(form, error.fieldErrors);
        }
        showFormError(form, error.message || '保存失败，请稍后重试');
        setBusy(button, false);
    }
}

/* ---------- 管理员：岗位管理 ---------- */

function openRecruitmentFormModal(recruitmentId) {
    state.modalRecruitmentId = recruitmentId ? Number(recruitmentId) : null;
    const editing = recruitmentId ? state.adminRecruitments.find((item) => item.id === Number(recruitmentId)) : null;
    const title = editing ? editing.title : '';
    const description = editing ? editing.description : '';
    const requirements = editing ? editing.requirements : '';
    const quota = editing ? editing.quota : 10;
    const deadline = editing ? editing.deadline : '';
    const body = '<form id="recruitment-form" class="form-grid" novalidate>'
        + '<p class="form-error" id="recruitment-error" role="alert" hidden></p>'
        + '<div class="form-row-2"><div class="field"><label class="field-label" for="rec-title">岗位名称 <span class="req">*</span></label>'
        + '<input class="input" id="rec-title" name="title" maxlength="80" placeholder="例如：春季乐手与主唱招新" value="' + esc(title) + '">'
        + '<p class="field-error" data-error-for="title" hidden></p></div>'
        + '<div class="field"><label class="field-label" for="rec-quota">计划名额 <span class="req">*</span></label>'
        + '<input class="input" id="rec-quota" name="quota" type="number" min="1" max="200" value="' + esc(quota) + '">'
        + '<p class="field-error" data-error-for="quota" hidden></p></div></div>'
        + '<div class="field"><label class="field-label" for="rec-deadline">报名截止日期 <span class="req">*</span></label>'
        + '<input class="input" id="rec-deadline" name="deadline" type="date" min="' + todayIso() + '" value="' + esc(deadline) + '">'
        + '<p class="field-hint"><span>截止日当天仍可报名，过期后自动停止接收新报名。</span></p>'
        + '<p class="field-error" data-error-for="deadline" hidden></p></div>'
        + '<div class="field"><label class="field-label" for="rec-description">岗位介绍 <span class="req">*</span>'
        + '<small><span id="rec-desc-count">' + description.length + '/1000</span></small></label>'
        + '<textarea class="textarea" id="rec-description" name="description" maxlength="1000" data-count="rec-desc-count" data-max="1000" '
        + 'placeholder="介绍岗位要做什么、适合谁、会收获什么（10-1000 字）">' + esc(description) + '</textarea>'
        + '<p class="field-error" data-error-for="description" hidden></p></div>'
        + '<div class="field"><label class="field-label" for="rec-requirements">招新要求 <span class="req">*</span>'
        + '<small><span id="rec-req-count">' + requirements.length + '/500</span></small></label>'
        + '<textarea class="textarea" id="rec-requirements" name="requirements" maxlength="500" data-count="rec-req-count" data-max="500" '
        + 'placeholder="写清基础要求、加分项和时间投入（5-500 字）">' + esc(requirements) + '</textarea>'
        + '<p class="field-error" data-error-for="requirements" hidden></p></div></form>';
    const foot = '<button class="btn btn-ghost" type="button" data-action="close-modal">取消</button>'
        + '<button class="btn btn-primary" type="submit" form="recruitment-form" id="recruitment-submit">' + (editing ? '保存修改' : '发布岗位') + '</button>';
    openModal({
        type: 'recruitment-form',
        size: 'lg',
        kicker: editing ? 'EDIT POSITION' : 'NEW POSITION',
        title: editing ? '编辑招新岗位' : '发布新岗位',
        subtitle: '内容会直接展示在「招新岗位」和社团详情页，发布后即可开始接收报名。',
        body: body,
        foot: foot,
        onMount: () => {
            const first = $('#rec-title');
            if (first) {
                first.focus();
            }
        },
        noAutoFocus: true
    });
}

async function handleRecruitmentSubmit(form) {
    clearFormErrors(form);
    const title = form.elements.title.value.trim();
    const description = form.elements.description.value.trim();
    const requirements = form.elements.requirements.value.trim();
    const quotaValue = form.elements.quota.value.trim();
    const quota = Number(quotaValue);
    const deadline = form.elements.deadline.value;
    let valid = true;
    if (title.length < 3 || title.length > 80) {
        setFieldError(form, 'title', '岗位名称需为 3-80 个字符');
        valid = false;
    }
    if (description.length < 10 || description.length > 1000) {
        setFieldError(form, 'description', '岗位介绍需为 10-1000 个字符');
        valid = false;
    }
    if (requirements.length < 5 || requirements.length > 500) {
        setFieldError(form, 'requirements', '招新要求需为 5-500 个字符');
        valid = false;
    }
    if (!Number.isInteger(quota) || quota < 1 || quota > 200) {
        setFieldError(form, 'quota', '名额需为 1-200 之间的整数');
        valid = false;
    }
    if (!/^\d{4}-\d{2}-\d{2}$/.test(deadline) || deadline < todayIso()) {
        setFieldError(form, 'deadline', '请选择今天或之后的截止日期');
        valid = false;
    }
    if (!valid) {
        return;
    }
    const editingId = state.modalRecruitmentId || null;
    const button = $('#recruitment-submit');
    setBusy(button, true, '保存中…');
    try {
        const payload = { title: title, description: description, requirements: requirements, quota: quota, deadline: deadline };
        if (editingId) {
            await api('/api/admin/recruitments/' + editingId, { method: 'PUT', body: payload });
        } else {
            await api('/api/admin/recruitments', { method: 'POST', body: payload });
        }
        closeModal();
        invalidateCatalog();
        toast(editingId ? '岗位修改已保存' : '新岗位已发布，学生现在可以看到并报名', 'success');
        await reloadAdminData();
        paintAdmin();
        ensureCatalog().catch(() => {});
    } catch (error) {
        if (error.fieldErrors) {
            applyServerFieldErrors(form, error.fieldErrors);
        }
        showFormError(form, error.message || '保存失败，请稍后重试');
        setBusy(button, false);
    }
}

function askToggleRecruitment(recruitmentId, targetStatus) {
    const recruitment = state.adminRecruitments.find((item) => item.id === Number(recruitmentId));
    if (!recruitment) {
        return;
    }
    if (targetStatus === 'OPEN') {
        reopenRecruitment(recruitment.id);
        return;
    }
    openConfirmModal({
        title: '确认关闭这个岗位？',
        message: '关闭「' + recruitment.title + '」后，学生将无法继续提交新报名；已经收到的报名仍然可以在工作台正常审核。',
        confirmText: '确认关闭',
        confirmClass: 'btn-primary',
        onConfirm: async () => {
            await api('/api/admin/recruitments/' + recruitment.id + '/status', { method: 'PATCH', body: { status: 'CLOSED' } });
            closeModal();
            invalidateCatalog();
            toast('岗位已关闭，不再接收新报名', 'success');
            await reloadAdminData();
            paintAdmin();
            ensureCatalog().catch(() => {});
        }
    });
}

async function reopenRecruitment(recruitmentId) {
    try {
        await api('/api/admin/recruitments/' + recruitmentId + '/status', { method: 'PATCH', body: { status: 'OPEN' } });
        invalidateCatalog();
        toast('岗位已重新开放', 'success');
        await reloadAdminData();
        paintAdmin();
        ensureCatalog().catch(() => {});
    } catch (error) {
        toast(error.message || '操作失败，请稍后重试', 'error');
    }
}

function askDeleteRecruitment(recruitmentId) {
    const recruitment = state.adminRecruitments.find((item) => item.id === Number(recruitmentId));
    if (!recruitment) {
        return;
    }
    if (recruitment.applicationCount > 0) {
        toast('该岗位已有报名记录，无法删除，可以选择关闭岗位', 'error');
        return;
    }
    openConfirmModal({
        title: '确认删除这个岗位？',
        message: '删除「' + recruitment.title + '」后将无法恢复，学生也不能再看到或报名这个岗位。',
        confirmText: '确认删除',
        confirmClass: 'btn-coral',
        onConfirm: async () => {
            await api('/api/admin/recruitments/' + recruitment.id, { method: 'DELETE' });
            closeModal();
            invalidateCatalog();
            toast('岗位已删除', 'success');
            await reloadAdminData();
            paintAdmin();
            ensureCatalog().catch(() => {});
        }
    });
}

/* ---------- 滚动定位 ---------- */

function scrollToId(id) {
    const element = document.getElementById(id);
    if (element) {
        element.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
}

/* ---------- 事件委托 ---------- */

const ACTIONS = {
    'close-modal': () => closeModal(),
    'open-auth': (element) => {
        state.pendingAuthAction = null;
        openAuthModal(element.dataset.mode || 'login');
    },
    'auth-tab': (element) => switchAuthTab(element.dataset.mode),
    'demo-login': async (element) => demoLogin(element),
    'logout': async (element) => handleLogout(element),
    'open-assistant': () => goAsk(null),
    'ask-preset': (element) => goAsk(element.dataset.question || ''),
    'apply': (element) => openApplyModal(Number(element.dataset.id)),
    'open-recruitment': async (element) => openRecruitmentModal(Number(element.dataset.id)),
    'goto-source': (element) => {
        if (element.dataset.recruitmentId) {
            openRecruitmentModal(Number(element.dataset.recruitmentId));
        } else if (element.dataset.clubId) {
            closeModal();
            location.hash = '#/clubs/' + element.dataset.clubId;
        }
    },
    'filter-clubs': (element) => {
        state.clubCategory = element.dataset.category || 'ALL';
        $$('[data-action="filter-clubs"]').forEach((chip) => {
            const active = chip.dataset.category === state.clubCategory;
            chip.classList.toggle('is-active', active);
            chip.setAttribute('aria-pressed', String(active));
        });
        updateClubGrid();
    },
    'reset-club-filters': () => {
        state.clubCategory = 'ALL';
        state.clubQuery = '';
        const search = $('#club-search');
        if (search) {
            search.value = '';
        }
        $$('[data-action="filter-clubs"]').forEach((chip) => {
            const active = chip.dataset.category === 'ALL';
            chip.classList.toggle('is-active', active);
            chip.setAttribute('aria-pressed', String(active));
        });
        updateClubGrid();
    },
    'filter-jobs': (element) => {
        state.jobCategory = element.dataset.category || 'ALL';
        $$('[data-action="filter-jobs"]').forEach((chip) => {
            const active = chip.dataset.category === state.jobCategory;
            chip.classList.toggle('is-active', active);
            chip.setAttribute('aria-pressed', String(active));
        });
        updateJobsGrid();
    },
    'reset-job-filters': () => {
        state.jobCategory = 'ALL';
        state.jobQuery = '';
        state.jobOnlyAccepting = false;
        const search = $('#job-search');
        if (search) {
            search.value = '';
        }
        const toggle = $('#jobs-only-open');
        if (toggle) {
            toggle.checked = false;
        }
        $$('[data-action="filter-jobs"]').forEach((chip) => {
            const active = chip.dataset.category === 'ALL';
            chip.classList.toggle('is-active', active);
            chip.setAttribute('aria-pressed', String(active));
        });
        updateJobsGrid();
    },
    'scroll-to': (element) => scrollToId(element.dataset.target),
    'reload-app': () => location.reload(),
    'admin-tab': (element) => {
        state.adminTab = element.dataset.tab === 'recruitments' ? 'recruitments' : 'applications';
        paintAdmin();
    },
    'admin-filter-status': (element) => {
        state.adminStatusFilter = element.dataset.status || 'ALL';
        paintAdmin();
    },
    'admin-reset-filters': () => {
        state.adminStatusFilter = 'ALL';
        state.adminRecruitmentFilter = 'ALL';
        paintAdmin();
    },
    'open-review': (element) => openReviewModal(Number(element.dataset.id)),
    'quick-note': (element) => {
        const textarea = $('#review-note');
        if (!textarea) {
            return;
        }
        textarea.value = element.dataset.text || '';
        textarea.dispatchEvent(new Event('input', { bubbles: true }));
        textarea.focus();
        setFieldError(textarea.closest('form'), 'note', '');
    },
    'open-recruit-form': (element) => openRecruitmentFormModal(element.dataset.id ? Number(element.dataset.id) : null),
    'toggle-recruitment': (element) => askToggleRecruitment(Number(element.dataset.id), element.dataset.status),
    'delete-recruitment': (element) => askDeleteRecruitment(Number(element.dataset.id)),
    'confirm-ok': async (element) => handleConfirmOk(element),
    'withdraw-application': (element) => askWithdraw(Number(element.dataset.id)),
    'reapply': (element) => {
        const application = state.myApplications.find((item) => item.id === Number(element.dataset.id));
        if (application) {
            openApplyModal(application.recruitmentId, application);
        }
    },
    'switch-demo': async (element) => switchDemo(element.dataset.role || 'student')
};

document.addEventListener('click', (event) => {
    const overlay = event.target.closest('[data-modal-overlay]');
    if (overlay && event.target === overlay) {
        closeModal();
        return;
    }
    const target = event.target.closest('[data-action]');
    if (!target) {
        return;
    }
    const action = target.dataset.action;
    const handler = ACTIONS[action];
    if (handler) {
        event.preventDefault();
        handler(target);
    }
});

document.addEventListener('submit', (event) => {
    const form = event.target;
    if (!(form instanceof HTMLFormElement)) {
        return;
    }
    if (form.id === 'login-form') {
        event.preventDefault();
        handleLoginSubmit(form);
    } else if (form.id === 'register-form') {
        event.preventDefault();
        handleRegisterSubmit(form);
    } else if (form.id === 'apply-form') {
        event.preventDefault();
        handleApplySubmit(form);
    } else if (form.id === 'review-form') {
        event.preventDefault();
        handleReviewSubmit(form);
    } else if (form.id === 'recruitment-form') {
        event.preventDefault();
        handleRecruitmentSubmit(form);
    } else if (form.id === 'ai-form') {
        event.preventDefault();
        const input = $('#ai-input');
        if (input) {
            sendAiMessage(input.value);
        }
    }
});

document.addEventListener('input', (event) => {
    const target = event.target;
    if (!(target instanceof HTMLElement)) {
        return;
    }
    if (target.id === 'club-search') {
        state.clubQuery = target.value;
        updateClubGrid();
        return;
    }
    if (target.id === 'job-search') {
        state.jobQuery = target.value;
        updateJobsGrid();
        return;
    }
    if (target.id === 'ai-input') {
        updateAiCounter();
        return;
    }
    if (target.dataset && target.dataset.count) {
        const counter = document.getElementById(target.dataset.count);
        if (counter) {
            counter.textContent = target.value.length + ' / ' + target.dataset.max;
        }
        const form = target.closest('form');
        const fieldName = target.getAttribute('name');
        if (form && fieldName) {
            setFieldError(form, fieldName, '');
        }
    }
});

document.addEventListener('change', (event) => {
    const target = event.target;
    if (!(target instanceof HTMLElement)) {
        return;
    }
    if (target.id === 'jobs-only-open') {
        state.jobOnlyAccepting = target.checked;
        updateJobsGrid();
        return;
    }
    if (target.id === 'admin-recruitment-filter') {
        state.adminRecruitmentFilter = target.value;
        state.adminStatusFilter = state.adminStatusFilter || 'ALL';
        paintAdmin();
    }
});

document.addEventListener('keydown', (event) => {
    const target = event.target;
    if (event.key === 'Escape') {
        if (state.modalOpen) {
            closeModal();
        } else {
            closeMobileMenu();
        }
        return;
    }
    if (state.modalOpen && event.key === 'Tab') {
        const focusable = $$('.modal-dialog button:not([disabled]), .modal-dialog input:not([disabled]), .modal-dialog textarea:not([disabled]), .modal-dialog select:not([disabled]), .modal-dialog a[href]', $('#modal-root'))
            .filter((el) => el.offsetParent !== null);
        if (!focusable.length) {
            return;
        }
        const first = focusable[0];
        const last = focusable[focusable.length - 1];
        if (event.shiftKey && document.activeElement === first) {
            event.preventDefault();
            last.focus();
        } else if (!event.shiftKey && document.activeElement === last) {
            event.preventDefault();
            first.focus();
        }
        return;
    }
    if (target && target.id === 'ai-input' && event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
        event.preventDefault();
        if (!state.aiLoading) {
            sendAiMessage(target.value);
        }
    }
});

/* ---------- 启动 ---------- */

async function init() {
    try {
        await refreshCsrf();
    } catch (error) {
        // 初始化阶段如果取不到令牌，后续写操作会再次提示
    }
    try {
        const [meta, clubs, recruitments, session] = await Promise.all([
            api('/api/meta'),
            api('/api/clubs'),
            api('/api/recruitments'),
            api('/api/auth/session').catch(() => ({ authenticated: false, user: null }))
        ]);
        state.meta = meta;
        state.clubs = clubs;
        state.recruitments = recruitments;
        state.catalogAt = Date.now();
        state.user = session && session.authenticated ? session.user : null;
    } catch (error) {
        $('#app').innerHTML = fatalErrorView(error);
        return;
    }

    const menuToggle = $('#menu-toggle');
    const mobileNav = $('#mobile-nav');
    if (menuToggle && mobileNav) {
        menuToggle.addEventListener('click', () => {
            const nextOpen = mobileNav.hidden;
            mobileNav.hidden = !nextOpen;
            menuToggle.setAttribute('aria-expanded', String(nextOpen));
            menuToggle.setAttribute('aria-label', nextOpen ? '关闭菜单' : '打开菜单');
        });
    }
    window.addEventListener('hashchange', () => {
        handleRoute();
    });
    if (!location.hash) {
        history.replaceState(null, '', '#/');
    }
    await handleRoute();
}

document.addEventListener('DOMContentLoaded', init);
