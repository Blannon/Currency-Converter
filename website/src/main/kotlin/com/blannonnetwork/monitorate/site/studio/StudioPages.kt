package com.blannonnetwork.monitorate.site.studio

import com.blannonnetwork.monitorate.site.SiteProperties

/** Studio's few server-rendered pages. Everything else is drawn by studio.js from the JSON API. */
object StudioPages {
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun shell(site: SiteProperties, title: String, body: String, script: Boolean = false) = """<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="robots" content="noindex,nofollow"><title>${esc(title)} · MonitoRate Studio</title>
<link rel="icon" href="${site.href("favicon.svg")}"><link rel="stylesheet" href="${site.href("admin/studio.css")}">
</head><body>$body${if (script) """<script src="${site.href("admin/studio.js")}"></script>""" else ""}</body></html>"""

    fun login(site: SiteProperties, error: String?): String {
        val msg = when (error) {
            "wrong" -> "That password isn't right."
            "locked" -> "Too many tries. Wait 15 minutes and try again."
            else -> null
        }
        return shell(site, "Sign in", """
<main class="login"><form method="post" action="${site.href("admin/login")}" class="login-card">
<div class="brand"><span class="mark" aria-hidden="true"></span>MonitoRate <b>Studio</b></div>
<h1>Welcome back</h1><p class="muted">Your private writing room. Only you can sign in.</p>
${msg?.let { """<p class="error" role="alert">${esc(it)}</p>""" } ?: ""}
<label for="pw">Password</label><input id="pw" name="password" type="password" autocomplete="current-password" required autofocus>
<button class="btn primary wide" type="submit">Sign in</button>
</form></main>""")
    }

    fun app(site: SiteProperties, configJson: String): String = shell(site, "Posts", """
<script type="application/json" id="studio-config">${configJson.replace("</", "<\\/")}</script>
<div id="app" aria-live="polite"></div><div id="toast" role="status"></div>""", script = true)

    fun message(site: SiteProperties, title: String, text: String) = shell(site, title, """
<main class="login"><div class="login-card"><h1>${esc(title)}</h1><p>${esc(text)}</p>
<a class="btn" href="${site.href("admin/")}">Back to Studio</a></div></main>""")
}
