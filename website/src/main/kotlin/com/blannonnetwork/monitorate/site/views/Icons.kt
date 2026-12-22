package com.blannonnetwork.monitorate.site.views

/** Stroke icons drawn for the site (24px grid, currentColor), inlined so they cost no requests. */
object Icons {
    private fun svg(body: String, size: Int = 24) =
        """<svg aria-hidden="true" width="$size" height="$size" viewBox="0 0 24 24" fill="none" stroke="currentColor" """ +
            """stroke-width="2" stroke-linecap="round" stroke-linejoin="round">$body</svg>"""

    val menu = svg("""<path d="M4 7h16M4 12h16M4 17h16"/>""")
    val mark = """<svg aria-hidden="true" width="34" height="34" viewBox="0 0 34 34"><rect width="34" height="34" rx="10" fill="#FF6D00"/>""" +
        """<path d="M7 23l7-7 5 5 8-9" fill="none" stroke="#fff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>""" +
        """<path d="M21 12h6v6" fill="none" stroke="#fff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/></svg>"""
    val play = """<svg aria-hidden="true" width="22" height="24" viewBox="0 0 22 24"><path d="M1 1.5v21l11-10.5z" fill="#00D7FE"/>""" +
        """<path d="M1 1.5l11 10.5 3.6-3.4L2.2.8C1.7.5 1.3.8 1 1.5z" fill="#00F076"/><path d="M1 22.5l11-10.5 3.6 3.4L2.2 23.2c-.5.3-.9 0-1.2-.7z" fill="#FF3A44"/>""" +
        """<path d="M15.6 8.6L12 12l3.6 3.4 4.3-2.4c1-.6 1-1.4 0-2z" fill="#FFD400"/></svg>"""
    val arrowRight = svg("""<path d="M5 12h14M13 6l6 6-6 6"/>""", 20)
    val arrowDown = svg("""<path d="M12 5v14M6 13l6 6 6-6"/>""", 20)
    val check = svg("""<path d="M4 12.5l5 5L20 6.5"/>""", 20)
    val plane = svg("""<path d="M17.8 19.2L16 11l3.5-3.5C21 6 21.5 4 21 3c-1-.5-3 0-4.5 1.5L13 8 4.8 6.2c-.5-.1-.9.1-1.1.5l-.3.5c-.2.5-.1 1 .3 1.3L9 12l-2 3H4l-1 1 3 2 2 3 1-1v-3l3-2 3.5 5.3c.3.4.8.5 1.3.3l.5-.2c.4-.3.6-.7.5-1.2z"/>""")
    val bell = svg("""<path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/>""")
    val widget = svg("""<rect x="3" y="3" width="8" height="8" rx="2"/><rect x="13" y="3" width="8" height="8" rx="2"/><rect x="3" y="13" width="18" height="8" rx="2"/>""")
    val board = svg("""<rect x="3" y="4" width="18" height="14" rx="2"/><path d="M7 9h4M7 13h7M15 9h2M8 21h8"/>""")
    val card = svg("""<rect x="2" y="5" width="20" height="14" rx="2"/><path d="M2 10h20M6 15h4"/>""")
    val star = svg("""<path d="M12 3l2.8 5.7 6.2.9-4.5 4.4 1 6.2L12 17.3 6.5 20.2l1-6.2L3 9.6l6.2-.9z"/>""")
    val globe = svg("""<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/>""")
    val laptop = svg("""<rect x="4" y="4" width="16" height="11" rx="2"/><path d="M2 19h20"/>""")
    val home = svg("""<path d="M3 11l9-7 9 7"/><path d="M5 10v10h14V10"/><path d="M10 20v-5h4v5"/>""")
    val suitcase = svg("""<rect x="3" y="7" width="18" height="13" rx="2"/><path d="M9 7V5a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2v2M3 13h18"/>""")
    val phone = svg("""<rect x="6" y="2" width="12" height="20" rx="3"/><path d="M11 18h2"/>""")
    val shield = svg("""<path d="M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z"/><path d="M8.5 12l2.5 2.5 4.5-5"/>""")
    val box = svg("""<path d="M21 8l-9-5-9 5v8l9 5 9-5z"/><path d="M3 8l9 5 9-5M12 13v8"/>""")
    val send = svg("""<path d="M22 2L11 13"/><path d="M22 2l-7 20-4-9-9-4z"/>""")
    val swap = svg("""<path d="M7 4v16M7 20l-3-3M7 20l3-3M17 20V4M17 4l-3 3M17 4l3 3"/>""", 18)
}
