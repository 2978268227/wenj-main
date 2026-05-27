const state = {
    token: localStorage.getItem("cloudToken") || "",
    user: JSON.parse(localStorage.getItem("cloudUser") || "null"),
    mode: "login",
    folderId: null,
    folderName: "根目录"
};

const $ = (id) => document.getElementById(id);

function showToast(message) {
    const toast = $("toast");
    toast.textContent = message;
    toast.classList.remove("hidden");
    window.clearTimeout(showToast.timer);
    showToast.timer = window.setTimeout(() => toast.classList.add("hidden"), 3200);
}

async function api(path, options = {}) {
    const headers = options.headers || {};
    if (!(options.body instanceof FormData)) {
        headers["Content-Type"] = "application/json";
    }
    if (state.token) {
        headers.Authorization = `Bearer ${state.token}`;
    }
    const response = await fetch(path, { ...options, headers });
    const type = response.headers.get("content-type") || "";
    if (type.includes("application/json")) {
        const body = await response.json();
        if (!response.ok || body.success === false) {
            throw new Error(body.message || "请求失败");
        }
        return body.data;
    }
    if (!response.ok) {
        throw new Error("请求失败");
    }
    return response;
}

async function downloadAuthenticatedFile(fileId) {
    const response = await fetch(`/api/files/${fileId}/download`, {
        headers: { Authorization: `Bearer ${state.token}` }
    });
    if (!response.ok) {
        throw new Error("下载失败");
    }
    const disposition = response.headers.get("Content-Disposition") || "";
    let fileName = "download";
    const utf8Match = disposition.match(/filename\*=UTF-8''([^;]+)/i);
    const plainMatch = disposition.match(/filename="?([^";]+)"?/i);
    if (utf8Match) {
        fileName = decodeURIComponent(utf8Match[1]);
    } else if (plainMatch) {
        fileName = plainMatch[1];
    }
    const blob = await response.blob();
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = fileName;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
}

function switchAuth(mode) {
    state.mode = mode;
    $("loginTab").classList.toggle("active", mode === "login");
    $("registerTab").classList.toggle("active", mode === "register");
    $("nicknameField").classList.toggle("hidden", mode !== "register");
    $("roleField").classList.toggle("hidden", mode !== "register");
    $("authSubmit").textContent = mode === "login" ? "登录" : "注册";
}

function persistSession(token, user) {
    state.token = token;
    state.user = user;
    localStorage.setItem("cloudToken", token);
    localStorage.setItem("cloudUser", JSON.stringify(user));
}

function clearSession() {
    state.token = "";
    state.user = null;
    localStorage.removeItem("cloudToken");
    localStorage.removeItem("cloudUser");
}

function renderSession() {
    const loggedIn = Boolean(state.token && state.user);
    $("authView").classList.toggle("hidden", loggedIn);
    $("dashboardView").classList.toggle("hidden", !loggedIn);
    $("logoutBtn").classList.toggle("hidden", !loggedIn);
    if (!loggedIn) {
        return;
    }
    $("currentUser").textContent = `${state.user.nickname} (${state.user.username})`;
    $("currentRole").textContent = state.user.role;
    $("profileNickname").value = state.user.nickname;
    $("adminPanel").classList.toggle("hidden", state.user.role !== "ADMIN");
}

function formatBytes(value) {
    if (value < 1024) return `${value} B`;
    if (value < 1024 * 1024) return `${(value / 1024).toFixed(1)} KB`;
    return `${(value / 1024 / 1024).toFixed(1)} MB`;
}

function formatDate(value) {
    return value ? value.replace("T", " ").slice(0, 16) : "-";
}

async function loadFiles() {
    const suffix = state.folderId ? `?folderId=${state.folderId}` : "";
    const data = await api(`/api/files${suffix}`);
    $("currentFolderName").textContent = state.folderName;
    const rows = [];
    for (const folder of data.folders) {
        rows.push(`
            <tr>
                <td>${escapeHtml(folder.name)}</td>
                <td>文件夹</td>
                <td>-</td>
                <td>${formatDate(folder.createdAt)}</td>
                <td class="actions">
                    <button class="secondary" type="button" data-open-folder="${folder.id}" data-folder-name="${escapeAttr(folder.name)}">打开</button>
                </td>
            </tr>
        `);
    }
    for (const file of data.files) {
        rows.push(`
            <tr>
                <td>${escapeHtml(file.originalName)}</td>
                <td>${escapeHtml(file.contentType || "文件")}</td>
                <td>${formatBytes(file.sizeBytes)}</td>
                <td>${formatDate(file.updatedAt)}</td>
                <td class="actions">
                    <button class="secondary" type="button" data-download="${file.id}">下载</button>
                    <button class="secondary" type="button" data-rename="${file.id}" data-file-name="${escapeAttr(file.originalName)}">重命名</button>
                    <button class="secondary" type="button" data-share="${file.id}">分享</button>
                    <button class="danger" type="button" data-delete="${file.id}">删除</button>
                </td>
            </tr>
        `);
    }
    $("fileTable").innerHTML = rows.join("") || `<tr><td colspan="5">暂无文件</td></tr>`;
}

async function loadAdmin() {
    if (!state.user || state.user.role !== "ADMIN") return;
    const [users, files, storage] = await Promise.all([
        api("/api/admin/users"),
        api("/api/admin/files"),
        api("/api/admin/storage")
    ]);
    $("storageStats").innerHTML = `
        <div class="stat"><span class="label">文件总数</span><strong>${storage.totalFileCount}</strong></div>
        <div class="stat"><span class="label">已用空间</span><strong>${formatBytes(storage.totalUsedBytes)}</strong></div>
    `;
    $("adminUsers").innerHTML = users.map(user => `
        <li><strong>${escapeHtml(user.username)}</strong> ${escapeHtml(user.nickname)} <span class="badge">${user.role}</span></li>
    `).join("");
    $("adminFiles").innerHTML = files.map(file => `
        <li><strong>${escapeHtml(file.originalName)}</strong> ${formatBytes(file.sizeBytes)} by ${escapeHtml(file.ownerUsername)}</li>
    `).join("") || "<li>暂无文件</li>";
}

async function loadShares() {
    if (!state.token) return;
    const shares = await api("/api/shares");
    $("shareList").innerHTML = shares.map(share => {
        const url = `${location.origin}/api/public/shares/${share.shareToken}/download?code=`;
        const status = share.active ? "有效" : "已取消";
        return `
            <li>
                <strong>${escapeHtml(share.fileName)}</strong>
                <span class="badge">${status}</span>
                <div>到期：${formatDate(share.expireTime)}</div>
                <div class="share-result">${url}</div>
                <button class="danger" type="button" data-cancel-share="${share.id}" ${share.active ? "" : "disabled"}>取消分享</button>
            </li>
        `;
    }).join("") || "<li>暂无分享</li>";
}

function escapeHtml(value) {
    return String(value).replace(/[&<>"']/g, (char) => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        "\"": "&quot;",
        "'": "&#39;"
    }[char]));
}

function escapeAttr(value) {
    return escapeHtml(value).replace(/`/g, "&#96;");
}

function defaultExpireValue() {
    const date = new Date(Date.now() + 24 * 60 * 60 * 1000);
    const offset = date.getTimezoneOffset() * 60000;
    return new Date(date.getTime() - offset).toISOString().slice(0, 16);
}

$("loginTab").addEventListener("click", () => switchAuth("login"));
$("registerTab").addEventListener("click", () => switchAuth("register"));

$("authForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
        const username = $("username").value.trim();
        const password = $("password").value;
        if (state.mode === "register") {
            await api("/api/users/register", {
                method: "POST",
                body: JSON.stringify({
                    username,
                    password,
                    nickname: $("nickname").value.trim() || username,
                    role: $("role").value
                })
            });
            showToast("注册成功，请登录");
            switchAuth("login");
            return;
        }
        const data = await api("/api/users/login", {
            method: "POST",
            body: JSON.stringify({ username, password })
        });
        persistSession(data.token, data.user);
        renderSession();
        await loadFiles();
        await loadAdmin();
        await loadShares();
    } catch (error) {
        showToast(error.message);
    }
});

$("logoutBtn").addEventListener("click", () => {
    clearSession();
    renderSession();
});

$("profileForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
        const user = await api("/api/users/me", {
            method: "PUT",
            body: JSON.stringify({ nickname: $("profileNickname").value.trim() })
        });
        persistSession(state.token, user);
        renderSession();
        showToast("昵称已更新");
    } catch (error) {
        showToast(error.message);
    }
});

$("folderForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
        await api("/api/folders", {
            method: "POST",
            body: JSON.stringify({ name: $("folderName").value.trim(), parentId: state.folderId })
        });
        $("folderName").value = "";
        await loadFiles();
        showToast("文件夹已创建");
    } catch (error) {
        showToast(error.message);
    }
});

$("uploadForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
        const input = $("fileInput");
        if (!input.files.length) return;
        const form = new FormData();
        form.append("file", input.files[0]);
        if (state.folderId) form.append("folderId", state.folderId);
        await api("/api/files/upload", { method: "POST", body: form, headers: {} });
        input.value = "";
        await loadFiles();
        await loadAdmin();
        showToast("上传成功");
    } catch (error) {
        showToast(error.message);
    }
});

$("rootBtn").addEventListener("click", async () => {
    state.folderId = null;
    state.folderName = "根目录";
    await loadFiles();
});

$("fileTable").addEventListener("click", async (event) => {
    const button = event.target.closest("button");
    if (!button) return;
    try {
        if (button.dataset.openFolder) {
            state.folderId = button.dataset.openFolder;
            state.folderName = button.dataset.folderName;
            await loadFiles();
        }
        if (button.dataset.download) {
            await downloadAuthenticatedFile(button.dataset.download);
        }
        if (button.dataset.rename) {
            const name = window.prompt("请输入新文件名", button.dataset.fileName);
            if (!name) return;
            await api(`/api/files/${button.dataset.rename}/rename`, {
                method: "PUT",
                body: JSON.stringify({ name })
            });
            await loadFiles();
        }
        if (button.dataset.delete) {
            if (!window.confirm("确认删除该文件？")) return;
            await api(`/api/files/${button.dataset.delete}`, { method: "DELETE" });
            await loadFiles();
            await loadAdmin();
            await loadShares();
        }
        if (button.dataset.share) {
            $("shareFileId").value = button.dataset.share;
            $("shareCode").value = "";
            $("shareExpire").value = defaultExpireValue();
            $("shareResult").textContent = "";
        $("shareDialog").showModal();
        }
    } catch (error) {
        showToast(error.message);
    }
});

$("shareCancelBtn").addEventListener("click", () => $("shareDialog").close());

$("shareForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
        const data = await api("/api/shares", {
            method: "POST",
            body: JSON.stringify({
                fileId: Number($("shareFileId").value),
                extractionCode: $("shareCode").value.trim(),
                expireTime: $("shareExpire").value + ":00"
            })
        });
        const url = `${location.origin}/api/public/shares/${data.shareToken}/download?code=${encodeURIComponent($("shareCode").value.trim())}`;
        $("shareResult").innerHTML = `下载链接：<a href="${url}" target="_blank" rel="noreferrer">${url}</a>`;
        await loadShares();
    } catch (error) {
        showToast(error.message);
    }
});

$("shareList").addEventListener("click", async (event) => {
    const button = event.target.closest("button");
    if (!button || !button.dataset.cancelShare) return;
    try {
        await api(`/api/shares/${button.dataset.cancelShare}`, { method: "DELETE" });
        await loadShares();
        showToast("分享已取消");
    } catch (error) {
        showToast(error.message);
    }
});

$("refreshSharesBtn").addEventListener("click", async () => {
    try {
        await loadShares();
    } catch (error) {
        showToast(error.message);
    }
});

$("refreshAdminBtn").addEventListener("click", async () => {
    try {
        await loadAdmin();
    } catch (error) {
        showToast(error.message);
    }
});

renderSession();
if (state.token && state.user) {
    loadFiles().catch(error => showToast(error.message));
    loadAdmin().catch(error => showToast(error.message));
    loadShares().catch(error => showToast(error.message));
}
