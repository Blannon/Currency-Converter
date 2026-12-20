package com.blannonnetwork.monitorate.site.views

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Interface text for the languages the blog is published in. English pages live at the root; other languages
 * live under their code, such as /es/blog/. Each translated page links to its other versions (hreflang), so
 * Google shows each reader the version in their language.
 */
object I18n {
    const val DEFAULT = "en"

    /** Language code to its own name, in the order shown in the language switcher. */
    val languages = linkedMapOf(
        "en" to "English",
        "es" to "Español",
        "fr" to "Français",
        "pt" to "Português",
        "ar" to "العربية",
    )

    val translated get() = languages.keys - DEFAULT

    fun dir(lang: String) = if (lang == "ar") "rtl" else "ltr"

    /** The site path prefix for a language: "" for English, "es/" for Spanish. */
    fun prefix(lang: String) = if (lang == DEFAULT) "" else "$lang/"

    fun date(d: LocalDate, lang: String): String =
        d.format(DateTimeFormatter.ofPattern("d MMMM yyyy", if (lang == DEFAULT) Locale.UK else Locale.forLanguageTag(lang)))

    fun t(lang: String, key: String): String =
        strings[key]?.let { it[lang] ?: it.getValue(DEFAULT) } ?: error("missing text '$key'")

    /** Text the browser script needs, for the page's language. */
    fun script(lang: String): Map<String, String> = (scriptKeys + seasonKeys).associateWith { t(lang, it) }

    private val scriptKeys = listOf(
        "calc.mid", "calc.most", "calc.best", "calc.lose", "calc.open", "calc.partner",
        "calc.same", "calc.badAmount", "calc.nothing", "calc.feeOver", "calc.fixed",
        "share.copy", "share.copied", "share.native", "try.local",
        "rcard.eyebrow", "rcard.head", "rcard.more", "rcard.note", "rcard.text", "rcard.save", "rcard.label",
    )

    /** One festive greeting per holiday in seasons.json ("season." + its id). A test checks none is missing. */
    val seasonKeys get() = strings.keys.filter { it.startsWith("season.") && it != "season.cta" }

    private fun s(en: String, es: String, fr: String, pt: String, ar: String) =
        mapOf("en" to en, "es" to es, "fr" to fr, "pt" to pt, "ar" to ar)

    private val strings: Map<String, Map<String, String>> = mapOf(
        "season.cta" to s(
            "Sending money to family this season? See what really arrives",
            "¿Envías dinero a tu familia estas fiestas? Mira cuánto llega de verdad",
            "Vous envoyez de l'argent à vos proches ? Voyez ce qui arrive vraiment",
            "Vai enviar dinheiro à família nesta época? Veja quanto chega de verdade",
            "سترسل المال لعائلتك هذا الموسم؟ اعرف كم يصل فعلًا",
        ),
        "season.christmas" to s(
            "Merry Christmas from MonitoRate", "¡Feliz Navidad de parte de MonitoRate!", "Joyeux Noël de la part de MonitoRate",
            "Feliz Natal da MonitoRate", "عيد ميلاد مجيد من MonitoRate",
        ),
        "season.new-year" to s(
            "Happy New Year from MonitoRate", "¡Feliz Año Nuevo de parte de MonitoRate!", "Bonne année de la part de MonitoRate",
            "Feliz Ano Novo da MonitoRate", "سنة جديدة سعيدة من MonitoRate",
        ),
        "season.lunar-new-year" to s(
            "Happy Lunar New Year from MonitoRate", "¡Feliz Año Nuevo Lunar de parte de MonitoRate!",
            "Joyeux Nouvel An lunaire de la part de MonitoRate", "Feliz Ano Novo Lunar da MonitoRate", "سنة قمرية جديدة سعيدة من MonitoRate",
        ),
        "season.ramadan" to s(
            "Ramadan Kareem from MonitoRate", "Ramadán Kareem de parte de MonitoRate", "Ramadan Karim de la part de MonitoRate",
            "Ramadã Kareem da MonitoRate", "رمضان كريم من MonitoRate",
        ),
        "season.eid-al-fitr" to s(
            "Eid Mubarak from MonitoRate", "¡Eid Mubarak de parte de MonitoRate!", "Aïd Moubarak de la part de MonitoRate",
            "Eid Mubarak da MonitoRate", "عيد فطر مبارك من MonitoRate",
        ),
        "season.eid-al-adha" to s(
            "Eid al-Adha Mubarak from MonitoRate", "¡Eid al-Adha Mubarak de parte de MonitoRate!",
            "Aïd al-Adha Moubarak de la part de MonitoRate", "Eid al-Adha Mubarak da MonitoRate", "عيد أضحى مبارك من MonitoRate",
        ),
        "season.diwali" to s(
            "Happy Diwali from MonitoRate", "¡Feliz Diwali de parte de MonitoRate!", "Joyeux Diwali de la part de MonitoRate",
            "Feliz Diwali da MonitoRate", "ديوالي سعيد من MonitoRate",
        ),
        "season.jamhuri" to s(
            "Happy Jamhuri Day from MonitoRate", "¡Feliz Día de Jamhuri de parte de MonitoRate!",
            "Bonne fête de Jamhuri de la part de MonitoRate", "Feliz Dia de Jamhuri da MonitoRate", "يوم جمهوري سعيد من MonitoRate",
        ),
        "season.madaraka" to s(
            "Happy Madaraka Day from MonitoRate", "¡Feliz Día de Madaraka de parte de MonitoRate!",
            "Bonne fête de Madaraka de la part de MonitoRate", "Feliz Dia de Madaraka da MonitoRate", "يوم ماداراكا سعيد من MonitoRate",
        ),
        "season.mashujaa" to s(
            "Happy Mashujaa Day from MonitoRate", "¡Feliz Día de Mashujaa de parte de MonitoRate!",
            "Bonne fête de Mashujaa de la part de MonitoRate", "Feliz Dia de Mashujaa da MonitoRate", "يوم ماشوجا سعيد من MonitoRate",
        ),
        "skip" to s("Skip to content", "Ir al contenido", "Aller au contenu", "Ir para o conteúdo", "انتقل إلى المحتوى"),
        "nav.main" to s("Main", "Principal", "Principal", "Principal", "الرئيسية"),
        "nav.menu" to s("Menu", "Menú", "Menu", "Menu", "القائمة"),
        "nav.truecost" to s("True cost", "Costo real", "Coût réel", "Custo real", "التكلفة الحقيقية"),
        "nav.features" to s("Features", "Funciones", "Fonctions", "Recursos", "المزايا"),
        "nav.pro" to s("Pro", "Pro", "Pro", "Pro", "Pro"),
        "nav.import" to s("Import costs", "Importaciones", "Importations", "Importações", "تكاليف الاستيراد"),
        "nav.blog" to s("Blog", "Blog", "Blog", "Blog", "المدونة"),
        "nav.news" to s("News", "Noticias", "Actualités", "Notícias", "الأخبار"),
        "nav.scams" to s("Scam alerts", "Estafas", "Arnaques", "Golpes", "الاحتيال"),
        "foot.about" to s("About us", "Quiénes somos", "À propos", "Sobre nós", "من نحن"),
        "foot.support" to s("Support us", "Apóyanos", "Nous soutenir", "Apoie-nos", "ادعمنا"),
        "foot.disclaimer" to s("Disclaimer", "Aviso legal", "Avertissement", "Aviso legal", "إخلاء المسؤولية"),
        "note.news" to s(
            "Education, not advice. This article explains news and what it can mean for everyday money. It is not financial, investment, tax or legal advice, and it doesn't recommend buying or selling anything.",
            "Información, no asesoramiento. Este artículo explica noticias y lo que pueden significar para el dinero del día a día. No es asesoramiento financiero, de inversión, fiscal ni legal, y no recomienda comprar ni vender nada.",
            "De l'information, pas un conseil. Cet article explique l'actualité et ce qu'elle peut changer pour votre argent au quotidien. Ce n'est pas un conseil financier, d'investissement, fiscal ou juridique, ni une recommandation d'achat ou de vente.",
            "Informação, não aconselhamento. Este artigo explica notícias e o que podem significar para o dinheiro do dia a dia. Não é aconselhamento financeiro, de investimento, fiscal ou jurídico, nem recomenda comprar ou vender nada.",
            "للتثقيف لا للنصيحة. يشرح هذا المقال الأخبار وما قد تعنيه لأموالك اليومية. وهو ليس نصيحة مالية أو استثمارية أو ضريبية أو قانونية، ولا يوصي بشراء أو بيع أي شيء.",
        ),
        "note.scams" to s(
            "Lost money to a scam? Contact your bank or mobile-money provider right away, then report it. Find where to report in your country.",
            "¿Perdiste dinero en una estafa? Llama a tu banco o proveedor de dinero móvil de inmediato y denúncialo. Mira dónde denunciar en tu país.",
            "Vous avez perdu de l'argent ? Contactez tout de suite votre banque ou votre service de mobile money, puis signalez l'arnaque. Où signaler dans votre pays.",
            "Perdeu dinheiro num golpe? Contacte já o seu banco ou serviço de dinheiro móvel e denuncie. Veja onde denunciar no seu país.",
            "هل خسرت مالًا بسبب احتيال؟ اتصل بمصرفك أو مزوّد المحفظة الإلكترونية فورًا، ثم أبلغ عنه. اعرف أين تبلّغ في بلدك.",
        ),
        "note.more" to s("Read our disclaimer", "Lee nuestro aviso legal", "Lire notre avertissement", "Leia o nosso aviso legal", "اقرأ إخلاء المسؤولية"),
        "note.report" to s("Where to report a scam", "Dónde denunciar", "Où signaler une arnaque", "Onde denunciar", "أين تبلّغ عن الاحتيال"),
        "post.by" to s("By", "Por", "Par", "Por", "بقلم"),
        "nav.faq" to s("FAQ", "Preguntas", "FAQ", "Perguntas", "الأسئلة"),
        "app.get" to s("Get the app", "Descargar la app", "Obtenir l'app", "Baixar o app", "حمّل التطبيق"),
        "app.play" to s("Get it on Google Play", "Disponible en Google Play", "Disponible sur Google Play", "Disponível no Google Play", "احصل عليه من Google Play"),
        "home" to s("MonitoRate home", "Inicio de MonitoRate", "Accueil MonitoRate", "Início do MonitoRate", "الصفحة الرئيسية لـ MonitoRate"),
        "foot.tagline" to s(
            "The honest currency converter. MonitoRate never holds or moves your money.",
            "El conversor de divisas honesto. MonitoRate nunca guarda ni mueve tu dinero.",
            "Le convertisseur de devises honnête. MonitoRate ne détient ni ne transfère jamais votre argent.",
            "O conversor de moedas honesto. O MonitoRate nunca guarda nem movimenta o seu dinheiro.",
            "محوّل العملات الصادق. لا يحتفظ MonitoRate بأموالك ولا ينقلها أبدًا.",
        ),
        "foot.nav" to s("Footer", "Pie de página", "Pied de page", "Rodapé", "تذييل الصفحة"),
        "foot.privacy" to s("Privacy policy", "Política de privacidad", "Politique de confidentialité", "Política de privacidade", "سياسة الخصوصية"),
        "foot.rates" to s("Rates by Exchange Rate API", "Tipos de cambio de Exchange Rate API", "Taux fournis par Exchange Rate API", "Cotações da Exchange Rate API", "الأسعار من Exchange Rate API"),
        "foot.live" to s("Mid-market rates from %s.", "Tipos de cambio medios del %s.", "Taux moyens du marché du %s.", "Cotações médias de mercado de %s.", "أسعار السوق المتوسطة بتاريخ %s."),
        "foot.sample" to s(
            "Sample rates shown; the app always uses today's.",
            "Tipos de ejemplo; la app siempre usa los de hoy.",
            "Taux indicatifs ; l'app utilise toujours ceux du jour.",
            "Cotações de exemplo; o app sempre usa as de hoje.",
            "الأسعار المعروضة للتوضيح؛ يستخدم التطبيق دائمًا أسعار اليوم.",
        ),
        "foot.fees" to s(
            "Fees are estimates; check with the provider before you send.",
            "Las comisiones son estimaciones; confírmalas con el proveedor antes de enviar.",
            "Les frais sont des estimations ; vérifiez auprès du prestataire avant d'envoyer.",
            "As tarifas são estimativas; confirme com o provedor antes de enviar.",
            "الرسوم تقديرية؛ تحقّق منها لدى مزوّد الخدمة قبل الإرسال.",
        ),
        "foot.analytics" to s(
            "We measure visits with Google Analytics and Microsoft Clarity; see the privacy policy.",
            "Medimos las visitas con Google Analytics y Microsoft Clarity; consulta la política de privacidad.",
            "Nous mesurons les visites avec Google Analytics et Microsoft Clarity ; voir la politique de confidentialité.",
            "Medimos as visitas com Google Analytics e Microsoft Clarity; veja a política de privacidade.",
            "نقيس الزيارات باستخدام Google Analytics وMicrosoft Clarity؛ راجع سياسة الخصوصية.",
        ),
        "foot.nocookies" to s(
            "No cookies, no trackers on this site.",
            "Sin cookies ni rastreadores en este sitio.",
            "Aucun cookie ni traceur sur ce site.",
            "Sem cookies nem rastreadores neste site.",
            "لا ملفات تعريف ارتباط ولا أدوات تتبّع في هذا الموقع.",
        ),
        "blog.metatitle" to s(
            "Blog: money across borders, explained | MonitoRate",
            "Blog: el dinero entre países, explicado | MonitoRate",
            "Blog : l'argent à l'international, expliqué | MonitoRate",
            "Blog: dinheiro entre países, explicado | MonitoRate",
            "المدونة: المال عبر الحدود بوضوح | MonitoRate",
        ),
        "blog.metadesc" to s(
            "Guides for travellers, expats and freelancers on fees, exchange rates and getting more of your money where it needs to go.",
            "Guías para viajeros, expatriados y freelancers sobre comisiones, tipos de cambio y cómo hacer que llegue más de tu dinero.",
            "Des guides pour voyageurs, expatriés et freelances sur les frais, les taux de change et comment garder plus de votre argent.",
            "Guias para viajantes, expatriados e freelancers sobre tarifas, câmbio e como fazer chegar mais do seu dinheiro.",
            "أدلة للمسافرين والمغتربين والعاملين المستقلين حول الرسوم وأسعار الصرف وكيف يصل المزيد من أموالك إلى وجهتها.",
        ),
        "blog.pill" to s("The MonitoRate blog", "El blog de MonitoRate", "Le blog MonitoRate", "O blog do MonitoRate", "مدونة MonitoRate"),
        "blog.h1a" to s("Money across borders, ", "El dinero entre países, ", "L'argent sans frontières, ", "Dinheiro entre países, ", "المال عبر الحدود، "),
        "blog.h1b" to s("explained", "explicado", "expliqué", "explicado", "بوضوح"),
        "blog.lead" to s(
            "Plain-language guides to fees, exchange rates and keeping more of what you earn, send and spend.",
            "Guías claras sobre comisiones, tipos de cambio y cómo conservar más de lo que ganas, envías y gastas.",
            "Des guides clairs sur les frais, les taux de change et comment garder plus de ce que vous gagnez, envoyez et dépensez.",
            "Guias claros sobre tarifas, câmbio e como manter mais do que você ganha, envia e gasta.",
            "أدلة واضحة حول الرسوم وأسعار الصرف وكيف تحتفظ بالمزيد مما تكسبه وترسله وتنفقه.",
        ),
        "blog.empty" to s("The first posts are on their way.", "Los primeros artículos están en camino.", "Les premiers articles arrivent bientôt.", "Os primeiros artigos estão a caminho.", "المقالات الأولى في الطريق."),
        "blog.english" to s("More guides in English", "Más guías en inglés", "Plus de guides en anglais", "Mais guias em inglês", "مزيد من الأدلة بالإنجليزية"),
        "crumbs" to s("Breadcrumb", "Ruta de navegación", "Fil d'Ariane", "Trilha de navegação", "مسار التنقل"),
        "post.min" to s("%d min read", "%d min de lectura", "%d min de lecture", "%d min de leitura", "مدة القراءة: %d د"),
        "post.updated" to s("Updated", "Actualizado", "Mis à jour", "Atualizado", "حُدّث"),
        "post.photo" to s("Photo:", "Foto:", "Photo :", "Foto:", "الصورة:"),
        "post.on" to s("on", "en", "sur", "no", "على"),
        "post.readin" to s("Read in:", "Leer en:", "Lire en :", "Ler em:", "اقرأ بـ:"),
        "post.more" to s("Keep reading", "Sigue leyendo", "À lire aussi", "Continue lendo", "تابع القراءة"),
        "try.h2" to s("Try it with your own money", "Pruébalo con tu propio dinero", "Essayez avec votre argent", "Teste com o seu próprio dinheiro", "جرّبه بأموالك أنت"),
        "try.aria" to s("Try this example", "Prueba este ejemplo", "Essayez cet exemple", "Teste este exemplo", "جرّب هذا المثال"),
        "try.note" to s(
            "The example above, live. Change the amount or the currencies to match yours.",
            "El ejemplo de arriba, en vivo. Cambia el importe o las monedas para que coincidan con las tuyas.",
            "L'exemple ci-dessus, en direct. Changez le montant ou les devises selon votre situation.",
            "O exemplo acima, ao vivo. Mude o valor ou as moedas para os seus.",
            "المثال أعلاه بشكل مباشر. غيّر المبلغ أو العملات لتناسبك.",
        ),
        "try.local" to s(
            "The example above, switched to your currency (%s) from your device's time zone. Change the amount or currencies any time.",
            "El ejemplo de arriba, en tu moneda (%s) según la zona horaria de tu dispositivo. Cambia el importe o las monedas cuando quieras.",
            "L'exemple ci-dessus, dans votre devise (%s) d'après le fuseau horaire de votre appareil. Modifiez le montant ou les devises à tout moment.",
            "O exemplo acima, na sua moeda (%s) com base no fuso horário do seu aparelho. Mude o valor ou as moedas quando quiser.",
            "المثال أعلاه بعملتك (%s) وفق المنطقة الزمنية لجهازك. غيّر المبلغ أو العملات متى شئت.",
        ),
        "share.label" to s(
            "Found this useful? Share it with friends and groups.",
            "¿Te ha sido útil? Compártelo con amigos y grupos.",
            "Utile ? Partagez-le avec vos amis et vos groupes.",
            "Achou útil? Compartilhe com amigos e grupos.",
            "هل وجدته مفيدًا؟ شاركه مع أصدقائك ومجموعاتك.",
        ),
        "share.native" to s("Share…", "Compartir…", "Partager…", "Compartilhar…", "مشاركة…"),
        "share.copy" to s("Copy link", "Copiar enlace", "Copier le lien", "Copiar link", "نسخ الرابط"),
        "share.copied" to s("Link copied", "Enlace copiado", "Lien copié", "Link copiado", "تم نسخ الرابط"),
        "share.on" to s("Share on %s", "Compartir en %s", "Partager sur %s", "Compartilhar no %s", "مشاركة على %s"),
        "share.email" to s("Email", "Correo", "E-mail", "E-mail", "البريد"),
        "cta.strong" to s("See the real numbers for your own money.", "Mira las cifras reales de tu propio dinero.", "Voyez les vrais chiffres pour votre argent.", "Veja os números reais do seu dinheiro.", "اطّلع على الأرقام الحقيقية لأموالك."),
        "cta.rest" to s(" MonitoRate is free and works offline.", " MonitoRate es gratis y funciona sin conexión.", " MonitoRate est gratuit et fonctionne hors ligne.", " O MonitoRate é grátis e funciona offline.", " MonitoRate مجاني ويعمل دون اتصال."),
        "final.h2" to s("Your money, minus the surprises.", "Tu dinero, sin sorpresas.", "Votre argent, sans mauvaises surprises.", "Seu dinheiro, sem surpresas.", "أموالك، بلا مفاجآت."),
        "final.p" to s("Free on Google Play. Works offline from the first open.", "Gratis en Google Play. Funciona sin conexión desde el primer uso.", "Gratuit sur Google Play. Fonctionne hors ligne dès la première ouverture.", "Grátis no Google Play. Funciona offline desde a primeira abertura.", "مجاني على Google Play. يعمل دون اتصال من أول استخدام."),
        "calc.aria" to s("True cost calculator", "Calculadora del costo real", "Calculateur du coût réel", "Calculadora do custo real", "حاسبة التكلفة الحقيقية"),
        "calc.what" to s("What are you doing?", "¿Qué quieres hacer?", "Que faites-vous ?", "O que você está fazendo?", "ماذا تفعل؟"),
        "calc.RECEIVE" to s("Getting paid", "Cobrar", "Être payé", "Receber", "استلام الأموال"),
        "calc.SEND" to s("Sending money", "Enviar dinero", "Envoyer de l'argent", "Enviar dinheiro", "إرسال الأموال"),
        "calc.TRAVEL" to s("Spending abroad", "Gastar en el extranjero", "Dépenser à l'étranger", "Gastar no exterior", "الإنفاق في الخارج"),
        "calc.amount" to s("Amount", "Importe", "Montant", "Valor", "المبلغ"),
        "calc.from" to s("From", "De", "De", "De", "من"),
        "calc.to" to s("To", "A", "Vers", "Para", "إلى"),
        "calc.swap" to s("Swap currencies", "Intercambiar monedas", "Inverser les devises", "Inverter moedas", "تبديل العملتين"),
        "calc.mid" to s("Mid-market: ", "Tipo medio: ", "Taux moyen : ", "Câmbio médio: ", "سعر السوق المتوسط: "),
        "calc.most" to s(", the most anyone could ever get.", ", lo máximo que alguien podría recibir.", ", le maximum que l'on puisse obtenir.", ", o máximo que alguém poderia receber.", "، وهو أقصى ما يمكن الحصول عليه."),
        "calc.best" to s("Most arrives", "Llega más", "Le plus reçu", "Chega mais", "يصل أكثر"),
        "calc.lose" to s("You lose", "Pierdes", "Vous perdez", "Você perde", "تخسر"),
        "calc.open" to s("Open", "Abrir", "Ouvrir", "Abrir", "افتح"),
        "calc.partner" to s(
            "Partner link. We may earn a fee; the ranking is never paid.",
            "Enlace de socio. Podemos ganar una comisión; la clasificación nunca se paga.",
            "Lien partenaire. Nous pouvons toucher une commission ; le classement n'est jamais payé.",
            "Link de parceiro. Podemos ganhar uma comissão; a classificação nunca é paga.",
            "رابط شريك. قد نحصل على عمولة؛ لكن الترتيب لا يُدفع مقابله أبدًا.",
        ),
        "calc.same" to s(
            "Pick two different currencies to compare routes.",
            "Elige dos monedas distintas para comparar las opciones.",
            "Choisissez deux devises différentes pour comparer les options.",
            "Escolha duas moedas diferentes para comparar as opções.",
            "اختر عملتين مختلفتين لمقارنة الطرق.",
        ),
        "calc.badAmount" to s(
            "Type an amount above zero, like 2,500.50.",
            "Escribe un importe mayor que cero, como 2,500.50.",
            "Saisissez un montant supérieur à zéro, par exemple 2,500.50.",
            "Digite um valor maior que zero, como 2,500.50.",
            "اكتب مبلغًا أكبر من صفر، مثل 2,500.50.",
        ),
        "calc.fixed" to s(
            "Most of that is the fixed %s fee.",
            "Casi todo es la comisión fija de %s.",
            "L'essentiel vient des frais fixes de %s.",
            "A maior parte é a taxa fixa de %s.",
            "معظم ذلك هو الرسم الثابت البالغ %s.",
        ),
        // Shareable result card. {route} is the costliest route, {best} the cheapest; amounts are already formatted.
        "rcard.eyebrow" to s("Your result", "Tu resultado", "Votre résultat", "Seu resultado", "نتيجتك"),
        "rcard.head" to s(
            "{route} takes about {lost} ({pct}) of {amount}.",
            "{route} se queda con unos {lost} ({pct}) de {amount}.",
            "{route} prend environ {lost} ({pct}) sur {amount}.",
            "{route} fica com cerca de {lost} ({pct}) de {amount}.",
            "{route} يأخذ نحو {lost} ({pct}) من {amount}.",
        ),
        "rcard.more" to s(
            "{best} leaves you {diff} more.",
            "Con {best} te quedan {diff} más.",
            "Avec {best}, il vous reste {diff} de plus.",
            "Com {best}, sobram {diff} a mais.",
            "مع {best} يبقى لك {diff} إضافية.",
        ),
        "rcard.note" to s(
            "Estimates from providers' published fees and today's mid-market rate.",
            "Estimaciones con las comisiones publicadas y el tipo medio de hoy.",
            "Estimations d'après les frais publiés et le taux moyen du jour.",
            "Estimativas com as taxas publicadas e o câmbio médio de hoje.",
            "تقديرات وفق الرسوم المنشورة وسعر السوق المتوسط اليوم.",
        ),
        "rcard.text" to s(
            "{route} takes about {lost} ({pct}) of {amount}. {best} leaves {diff} more. How much is your route taking?",
            "{route} se queda con unos {lost} ({pct}) de {amount}. Con {best} quedan {diff} más. ¿Cuánto te quita el tuyo?",
            "{route} prend environ {lost} ({pct}) sur {amount}. Avec {best}, il reste {diff} de plus. Et le vôtre, il vous prend combien ?",
            "{route} fica com cerca de {lost} ({pct}) de {amount}. Com {best} sobram {diff} a mais. Quanto o seu leva?",
            "{route} يأخذ نحو {lost} ({pct}) من {amount}. مع {best} يبقى {diff} إضافية. كم تأخذ طريقتك؟",
        ),
        "rcard.save" to s("Save image", "Guardar imagen", "Enregistrer l'image", "Salvar imagem", "حفظ الصورة"),
        "rcard.label" to s(
            "Share this result",
            "Compartir este resultado",
            "Partager ce résultat",
            "Compartilhar este resultado",
            "شارك هذه النتيجة",
        ),
        "calc.nothing" to s("Nothing arrives", "No llega nada", "Rien n'arrive", "Nada chega", "لا يصل شيء"),
        "calc.feeOver" to s(
            "The fee is more than the amount.",
            "La comisión supera el importe.",
            "Les frais dépassent le montant.",
            "A taxa é maior que o valor.",
            "الرسوم أكبر من المبلغ.",
        ),
    )
}
