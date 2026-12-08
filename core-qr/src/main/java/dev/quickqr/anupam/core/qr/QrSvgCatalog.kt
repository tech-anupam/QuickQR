package dev.quickqr.anupam.core.qr

import dev.quickqr.anupam.core.model.QrType

enum class QrSvgCategory(val title: String) {
    SOCIAL("Social"),
    MESSAGING("Chat"),
    PAYMENTS("Pay & Files"),
    GENERAL("Tools"),
    STYLE("Shapes & Fun")
}

sealed class SvgPrimitive {
    data class PathCmd(val d: String) : SvgPrimitive()
    data class CircleCmd(val cx: Float, val cy: Float, val r: Float) : SvgPrimitive()
    data class RectCmd(val x: Float, val y: Float, val w: Float, val h: Float, val rx: Float = 0f) : SvgPrimitive()
    data class LineCmd(val x1: Float, val y1: Float, val x2: Float, val y2: Float) : SvgPrimitive()
}

data class QrSvgIconDef(
    val key: String,
    val title: String,
    val category: QrSvgCategory,
    val brandColor: Long,
    val filled: Boolean,
    val elements: List<SvgPrimitive>
)

object QrSvgCatalog {
    val all: List<QrSvgIconDef> = listOf(
        QrSvgIconDef(
            key = "YOUTUBE",
            title = "YouTube",
            category = QrSvgCategory.SOCIAL,
            brandColor = 0xFFFF0000,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M23.498 6.186a3.016 3.016 0 0 0-2.122-2.136C19.505 3.545 12 3.545 12 3.545s-7.505 0-9.377.505A3.017 3.017 0 0 0 .502 6.186C0 8.07 0 12 0 12s0 3.93.502 5.814a3.016 3.016 0 0 0 2.122 2.136c1.871.505 9.376.505 9.376.505s7.505 0 9.377-.505a3.015 3.015 0 0 0 2.122-2.136C24 15.93 24 12 24 12s0-3.93-.502-5.814zM9.545 15.568V8.432L15.818 12l-6.273 3.568z")
            )
        ),
        QrSvgIconDef(
            key = "INSTAGRAM",
            title = "Instagram",
            category = QrSvgCategory.SOCIAL,
            brandColor = 0xFFE4405F,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M7.0301.084c-1.2768.0602-2.1487.264-2.911.5634-.7888.3075-1.4575.72-2.1228 1.3877-.6652.6677-1.075 1.3368-1.3802 2.127-.2954.7638-.4956 1.6365-.552 2.914-.0564 1.2775-.0689 1.6882-.0626 4.947.0062 3.2586.0206 3.6671.0825 4.9473.061 1.2765.264 2.1482.5635 2.9107.308.7889.72 1.4573 1.388 2.1228.6679.6655 1.3365 1.0743 2.1285 1.38.7632.295 1.6361.4961 2.9134.552 1.2773.056 1.6884.069 4.9462.0627 3.2578-.0062 3.668-.0207 4.9478-.0814 1.28-.0607 2.147-.2652 2.9098-.5633.7889-.3086 1.4578-.72 2.1228-1.3881.665-.6682 1.0745-1.3378 1.3795-2.1284.2957-.7632.4966-1.636.552-2.9124.056-1.2809.0692-1.6898.063-4.948-.0063-3.2583-.021-3.6668-.0817-4.9465-.0607-1.2797-.264-2.1487-.5633-2.9117-.3084-.7889-.72-1.4568-1.3876-2.1228C21.2982 1.33 20.628.9208 19.8378.6165 19.074.321 18.2017.1197 16.9244.0645 15.6471.0093 15.236-.005 11.977.0014 8.718.0076 8.31.0215 7.0301.0839m.1402 21.6932c-1.17-.0509-1.8053-.2453-2.2287-.408-.5606-.216-.96-.4771-1.3819-.895-.422-.4178-.6811-.8186-.9-1.378-.1644-.4234-.3624-1.058-.4171-2.228-.0595-1.2645-.072-1.6442-.079-4.848-.007-3.2037.0053-3.583.0607-4.848.05-1.169.2456-1.805.408-2.2282.216-.5613.4762-.96.895-1.3816.4188-.4217.8184-.6814 1.3783-.9003.423-.1651 1.0575-.3614 2.227-.4171 1.2655-.06 1.6447-.072 4.848-.079 3.2033-.007 3.5835.005 4.8495.0608 1.169.0508 1.8053.2445 2.228.408.5608.216.96.4754 1.3816.895.4217.4194.6816.8176.9005 1.3787.1653.4217.3617 1.056.4169 2.2263.0602 1.2655.0739 1.645.0796 4.848.0058 3.203-.0055 3.5834-.061 4.848-.051 1.17-.245 1.8055-.408 2.2294-.216.5604-.4763.96-.8954 1.3814-.419.4215-.8181.6811-1.3783.9-.4224.1649-1.0577.3617-2.2262.4174-1.2656.0595-1.6448.072-4.8493.079-3.2045.007-3.5825-.006-4.848-.0608M16.953 5.5864A1.44 1.44 0 1 0 18.39 4.144a1.44 1.44 0 0 0-1.437 1.4424M5.8385 12.012c.0067 3.4032 2.7706 6.1557 6.173 6.1493 3.4026-.0065 6.157-2.7701 6.1506-6.1733-.0065-3.4032-2.771-6.1565-6.174-6.1498-3.403.0067-6.156 2.771-6.1496 6.1738M8 12.0077a4 4 0 1 1 4.008 3.9921A3.9996 3.9996 0 0 1 8 12.0077")
            )
        ),
        QrSvgIconDef(
            key = "WHATSAPP",
            title = "WhatsApp",
            category = QrSvgCategory.MESSAGING,
            brandColor = 0xFF25D366,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M17.472 14.382c-.297-.149-1.758-.867-2.03-.967-.273-.099-.471-.148-.67.15-.197.297-.767.966-.94 1.164-.173.199-.347.223-.644.075-.297-.15-1.255-.463-2.39-1.475-.883-.788-1.48-1.761-1.653-2.059-.173-.297-.018-.458.13-.606.134-.133.298-.347.446-.52.149-.174.198-.298.298-.497.099-.198.05-.371-.025-.52-.075-.149-.669-1.612-.916-2.207-.242-.579-.487-.5-.669-.51-.173-.008-.371-.01-.57-.01-.198 0-.52.074-.792.372-.272.297-1.04 1.016-1.04 2.479 0 1.462 1.065 2.875 1.213 3.074.149.198 2.096 3.2 5.077 4.487.709.306 1.262.489 1.694.625.712.227 1.36.195 1.871.118.571-.085 1.758-.719 2.006-1.413.248-.694.248-1.289.173-1.413-.074-.124-.272-.198-.57-.347m-5.421 7.403h-.004a9.87 9.87 0 01-5.031-1.378l-.361-.214-3.741.982.998-3.648-.235-.374a9.86 9.86 0 01-1.51-5.26c.001-5.45 4.436-9.884 9.888-9.884 2.64 0 5.122 1.03 6.988 2.898a9.825 9.825 0 012.893 6.994c-.003 5.45-4.437 9.884-9.885 9.884m8.413-18.297A11.815 11.815 0 0012.05 0C5.495 0 .16 5.335.157 11.892c0 2.096.547 4.142 1.588 5.945L.057 24l6.305-1.654a11.882 11.882 0 005.683 1.448h.005c6.554 0 11.89-5.335 11.893-11.893a11.821 11.821 0 00-3.48-8.413Z")
            )
        ),
        QrSvgIconDef(
            key = "TELEGRAM",
            title = "Telegram",
            category = QrSvgCategory.MESSAGING,
            brandColor = 0xFF26A5E4,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M11.944 0A12 12 0 0 0 0 12a12 12 0 0 0 12 12 12 12 0 0 0 12-12A12 12 0 0 0 12 0a12 12 0 0 0-.056 0zm4.962 7.224c.1-.002.321.023.465.14a.506.506 0 0 1 .171.325c.016.093.036.306.02.472-.18 1.898-.962 6.502-1.36 8.627-.168.9-.499 1.201-.82 1.23-.696.065-1.225-.46-1.9-.902-1.056-.693-1.653-1.124-2.678-1.8-1.185-.78-.417-1.21.258-1.91.177-.184 3.247-2.977 3.307-3.23.007-.032.014-.15-.056-.212s-.174-.041-.249-.024c-.106.024-1.793 1.14-5.061 3.345-.48.33-.913.49-1.302.48-.428-.008-1.252-.241-1.865-.44-.752-.245-1.349-.374-1.297-.789.027-.216.325-.437.893-.663 3.498-1.524 5.83-2.529 6.998-3.014 3.332-1.386 4.025-1.627 4.476-1.635z")
            )
        ),
        QrSvgIconDef(
            key = "X",
            title = "X",
            category = QrSvgCategory.SOCIAL,
            brandColor = 0xFF111827,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M14.234 10.162 22.977 0h-2.072l-7.591 8.824L7.251 0H.258l9.168 13.343L.258 24H2.33l8.016-9.318L16.749 24h6.993zm-2.837 3.299-.929-1.329L3.076 1.56h3.182l5.965 8.532.929 1.329 7.754 11.09h-3.182z")
            )
        ),
        QrSvgIconDef(
            key = "FACEBOOK",
            title = "Facebook",
            category = QrSvgCategory.SOCIAL,
            brandColor = 0xFF0866FF,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M9.101 23.691v-7.98H6.627v-3.667h2.474v-1.58c0-4.085 1.848-5.978 5.858-5.978.401 0 .955.042 1.468.103a8.68 8.68 0 0 1 1.141.195v3.325a8.623 8.623 0 0 0-.653-.036 26.805 26.805 0 0 0-.733-.009c-.707 0-1.259.096-1.675.309a1.686 1.686 0 0 0-.679.622c-.258.42-.374.995-.374 1.752v1.297h3.919l-.386 2.103-.287 1.564h-3.246v8.245C19.396 23.238 24 18.179 24 12.044c0-6.627-5.373-12-12-12s-12 5.373-12 12c0 5.628 3.874 10.35 9.101 11.647Z")
            )
        ),
        QrSvgIconDef(
            key = "TIKTOK",
            title = "TikTok",
            category = QrSvgCategory.SOCIAL,
            brandColor = 0xFF111827,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M12.525.02c1.31-.02 2.61-.01 3.91-.02.08 1.53.63 3.09 1.75 4.17 1.12 1.11 2.7 1.62 4.24 1.79v4.03c-1.44-.05-2.89-.35-4.2-.97-.57-.26-1.1-.59-1.62-.93-.01 2.92.01 5.84-.02 8.75-.08 1.4-.54 2.79-1.35 3.94-1.31 1.92-3.58 3.17-5.91 3.21-1.43.08-2.86-.31-4.08-1.03-2.02-1.19-3.44-3.37-3.65-5.71-.02-.5-.03-1-.01-1.49.18-1.9 1.12-3.72 2.58-4.96 1.66-1.44 3.98-2.13 6.15-1.72.02 1.48-.04 2.96-.04 4.44-.99-.32-2.15-.23-3.02.37-.63.41-1.11 1.04-1.36 1.75-.21.51-.15 1.07-.14 1.61.24 1.64 1.82 3.02 3.5 2.87 1.12-.01 2.19-.66 2.77-1.61.19-.33.4-.67.41-1.06.1-1.79.06-3.57.07-5.36.01-4.03-.01-8.05.02-12.07z")
            )
        ),
        QrSvgIconDef(
            key = "SPOTIFY",
            title = "Spotify",
            category = QrSvgCategory.SOCIAL,
            brandColor = 0xFF1DB954,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M12 0C5.4 0 0 5.4 0 12s5.4 12 12 12 12-5.4 12-12S18.66 0 12 0zm5.521 17.34c-.24.359-.66.48-1.021.24-2.82-1.74-6.36-2.101-10.561-1.141-.418.122-.779-.179-.899-.539-.12-.421.18-.78.54-.9 4.56-1.021 8.52-.6 11.64 1.32.42.18.479.659.301 1.02zm1.44-3.3c-.301.42-.841.6-1.262.3-3.239-1.98-8.159-2.58-11.939-1.38-.479.12-1.02-.12-1.14-.6-.12-.48.12-1.021.6-1.141C9.6 9.9 15 10.561 18.72 12.84c.361.181.54.78.241 1.2zm.12-3.36C15.24 8.4 8.82 8.16 5.16 9.301c-.6.179-1.2-.181-1.38-.721-.18-.601.18-1.2.72-1.381 4.26-1.26 11.28-1.02 15.721 1.621.539.3.719 1.02.419 1.56-.299.421-1.02.599-1.559.3z")
            )
        ),
        QrSvgIconDef(
            key = "DISCORD",
            title = "Discord",
            category = QrSvgCategory.MESSAGING,
            brandColor = 0xFF5865F2,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M20.317 4.3698a19.7913 19.7913 0 00-4.8851-1.5152.0741.0741 0 00-.0785.0371c-.211.3753-.4447.8648-.6083 1.2495-1.8447-.2762-3.68-.2762-5.4868 0-.1636-.3933-.4058-.8742-.6177-1.2495a.077.077 0 00-.0785-.037 19.7363 19.7363 0 00-4.8852 1.515.0699.0699 0 00-.0321.0277C.5334 9.0458-.319 13.5799.0992 18.0578a.0824.0824 0 00.0312.0561c2.0528 1.5076 4.0413 2.4228 5.9929 3.0294a.0777.0777 0 00.0842-.0276c.4616-.6304.8731-1.2952 1.226-1.9942a.076.076 0 00-.0416-.1057c-.6528-.2476-1.2743-.5495-1.8722-.8923a.077.077 0 01-.0076-.1277c.1258-.0943.2517-.1923.3718-.2914a.0743.0743 0 01.0776-.0105c3.9278 1.7933 8.18 1.7933 12.0614 0a.0739.0739 0 01.0785.0095c.1202.099.246.1981.3728.2924a.077.077 0 01-.0066.1276 12.2986 12.2986 0 01-1.873.8914.0766.0766 0 00-.0407.1067c.3604.698.7719 1.3628 1.225 1.9932a.076.076 0 00.0842.0286c1.961-.6067 3.9495-1.5219 6.0023-3.0294a.077.077 0 00.0313-.0552c.5004-5.177-.8382-9.6739-3.5485-13.6604a.061.061 0 00-.0312-.0286zM8.02 15.3312c-1.1825 0-2.1569-1.0857-2.1569-2.419 0-1.3332.9555-2.4189 2.157-2.4189 1.2108 0 2.1757 1.0952 2.1568 2.419 0 1.3332-.9555 2.4189-2.1569 2.4189zm7.9748 0c-1.1825 0-2.1569-1.0857-2.1569-2.419 0-1.3332.9554-2.4189 2.1569-2.4189 1.2108 0 2.1757 1.0952 2.1568 2.419 0 1.3332-.946 2.4189-2.1568 2.4189Z")
            )
        ),
        QrSvgIconDef(
            key = "GITHUB",
            title = "GitHub",
            category = QrSvgCategory.SOCIAL,
            brandColor = 0xFF181717,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M12 .297c-6.63 0-12 5.373-12 12 0 5.303 3.438 9.8 8.205 11.385.6.113.82-.258.82-.577 0-.285-.01-1.04-.015-2.04-3.338.724-4.042-1.61-4.042-1.61C4.422 18.07 3.633 17.7 3.633 17.7c-1.087-.744.084-.729.084-.729 1.205.084 1.838 1.236 1.838 1.236 1.07 1.835 2.809 1.305 3.495.998.108-.776.417-1.305.76-1.605-2.665-.3-5.466-1.332-5.466-5.93 0-1.31.465-2.38 1.235-3.22-.135-.303-.54-1.523.105-3.176 0 0 1.005-.322 3.3 1.23.96-.267 1.98-.399 3-.405 1.02.006 2.04.138 3 .405 2.28-1.552 3.285-1.23 3.285-1.23.645 1.653.24 2.873.12 3.176.765.84 1.23 1.91 1.23 3.22 0 4.61-2.805 5.625-5.475 5.92.42.36.81 1.096.81 2.22 0 1.606-.015 2.896-.015 3.286 0 .315.21.69.825.57C20.565 22.092 24 17.592 24 12.297c0-6.627-5.373-12-12-12")
            )
        ),
        QrSvgIconDef(
            key = "SNAPCHAT",
            title = "Snapchat",
            category = QrSvgCategory.SOCIAL,
            brandColor = 0xFFD97706,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M12.206.793c.99 0 4.347.276 5.93 3.821.529 1.193.403 3.219.299 4.847l-.003.06c-.012.18-.022.345-.03.51.075.045.203.09.401.09.3-.016.659-.12 1.033-.301.165-.088.344-.104.464-.104.182 0 .359.029.509.09.45.149.734.479.734.838.015.449-.39.839-1.213 1.168-.089.029-.209.075-.344.119-.45.135-1.139.36-1.333.81-.09.224-.061.524.12.868l.015.015c.06.136 1.526 3.475 4.791 4.014.255.044.435.27.42.509 0 .075-.015.149-.045.225-.24.569-1.273.988-3.146 1.271-.059.091-.12.375-.164.57-.029.179-.074.36-.134.553-.076.271-.27.405-.555.405h-.03c-.135 0-.313-.031-.538-.074-.36-.075-.765-.135-1.273-.135-.3 0-.599.015-.913.074-.6.104-1.123.464-1.723.884-.853.599-1.826 1.288-3.294 1.288-.06 0-.119-.015-.18-.015h-.149c-1.468 0-2.427-.675-3.279-1.288-.599-.42-1.107-.779-1.707-.884-.314-.045-.629-.074-.928-.074-.54 0-.958.089-1.272.149-.211.043-.391.074-.54.074-.374 0-.523-.224-.583-.42-.061-.192-.09-.389-.135-.567-.046-.181-.105-.494-.166-.57-1.918-.222-2.95-.642-3.189-1.226-.031-.063-.052-.15-.055-.225-.015-.243.165-.465.42-.509 3.264-.54 4.73-3.879 4.791-4.02l.016-.029c.18-.345.224-.645.119-.869-.195-.434-.884-.658-1.332-.809-.121-.029-.24-.074-.346-.119-1.107-.435-1.257-.93-1.197-1.273.09-.479.674-.793 1.168-.793.146 0 .27.029.383.074.42.194.789.3 1.104.3.234 0 .384-.06.465-.105l-.046-.569c-.098-1.626-.225-3.651.307-4.837C7.392 1.077 10.739.807 11.727.807l.419-.015h.06z")
            )
        ),
        QrSvgIconDef(
            key = "REDDIT",
            title = "Reddit",
            category = QrSvgCategory.SOCIAL,
            brandColor = 0xFFFF4500,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M12 0C5.373 0 0 5.373 0 12c0 3.314 1.343 6.314 3.515 8.485l-2.286 2.286C.775 23.225 1.097 24 1.738 24H12c6.627 0 12-5.373 12-12S18.627 0 12 0Zm4.388 3.199c1.104 0 1.999.895 1.999 1.999 0 1.105-.895 2-1.999 2-.946 0-1.739-.657-1.947-1.539v.002c-1.147.162-2.032 1.15-2.032 2.341v.007c1.776.067 3.4.567 4.686 1.363.473-.363 1.064-.58 1.707-.58 1.547 0 2.802 1.254 2.802 2.802 0 1.117-.655 2.081-1.601 2.531-.088 3.256-3.637 5.876-7.997 5.876-4.361 0-7.905-2.617-7.998-5.87-.954-.447-1.614-1.415-1.614-2.538 0-1.548 1.255-2.802 2.803-2.802.645 0 1.239.218 1.712.585 1.275-.79 2.881-1.291 4.64-1.365v-.01c0-1.663 1.263-3.034 2.88-3.207.188-.911.993-1.595 1.959-1.595Zm-8.085 8.376c-.784 0-1.459.78-1.506 1.797-.047 1.016.64 1.429 1.426 1.429.786 0 1.371-.369 1.418-1.385.047-1.017-.553-1.841-1.338-1.841Zm7.406 0c-.786 0-1.385.824-1.338 1.841.047 1.017.634 1.385 1.418 1.385.785 0 1.473-.413 1.426-1.429-.046-1.017-.721-1.797-1.506-1.797Zm-3.703 4.013c-.974 0-1.907.048-2.77.135-.147.015-.241.168-.183.305.483 1.154 1.622 1.964 2.953 1.964 1.33 0 2.47-.81 2.953-1.964.057-.137-.037-.29-.184-.305-.863-.087-1.795-.135-2.769-.135Z")
            )
        ),
        QrSvgIconDef(
            key = "GMAIL",
            title = "Gmail",
            category = QrSvgCategory.MESSAGING,
            brandColor = 0xFFEA4335,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M24 5.457v13.909c0 .904-.732 1.636-1.636 1.636h-3.819V11.73L12 16.64l-6.545-4.91v9.273H1.636A1.636 1.636 0 0 1 0 19.366V5.457c0-2.023 2.309-3.178 3.927-1.964L5.455 4.64 12 9.548l6.545-4.91 1.528-1.145C21.69 2.28 24 3.434 24 5.457z")
            )
        ),
        QrSvgIconDef(
            key = "PAYPAL",
            title = "PayPal",
            category = QrSvgCategory.PAYMENTS,
            brandColor = 0xFF00457C,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M15.607 4.653H8.941L6.645 19.251H1.82L4.862 0h7.995c3.754 0 6.375 2.294 6.473 5.513-.648-.478-2.105-.86-3.722-.86m6.57 5.546c0 3.41-3.01 6.853-6.958 6.853h-2.493L11.595 24H6.74l1.845-11.538h3.592c4.208 0 7.346-3.634 7.153-6.949a5.24 5.24 0 0 1 2.848 4.686M9.653 5.546h6.408c.907 0 1.942.222 2.363.541-.195 2.741-2.655 5.483-6.441 5.483H8.714Z")
            )
        ),
        QrSvgIconDef(
            key = "BITCOIN",
            title = "Bitcoin",
            category = QrSvgCategory.PAYMENTS,
            brandColor = 0xFFF7931A,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M23.638 14.904c-1.602 6.43-8.113 10.34-14.542 8.736C2.67 22.05-1.244 15.525.362 9.105 1.962 2.67 8.475-1.243 14.9.358c6.43 1.605 10.342 8.115 8.738 14.548v-.002zm-6.35-4.613c.24-1.59-.974-2.45-2.64-3.03l.54-2.153-1.315-.33-.525 2.107c-.345-.087-.705-.167-1.064-.25l.526-2.127-1.32-.33-.54 2.165c-.285-.067-.565-.132-.84-.2l-1.815-.45-.35 1.407s.975.225.955.236c.535.136.63.486.615.766l-1.477 5.92c-.075.166-.24.406-.614.314.015.02-.96-.24-.96-.24l-.66 1.51 1.71.426.93.242-.54 2.19 1.32.327.54-2.17c.36.1.705.19 1.05.273l-.51 2.154 1.32.33.545-2.19c2.24.427 3.93.257 4.64-1.774.57-1.637-.03-2.58-1.217-3.196.854-.193 1.5-.76 1.68-1.93h.01zm-3.01 4.22c-.404 1.64-3.157.75-4.05.53l.72-2.9c.896.23 3.757.67 3.33 2.37zm.41-4.24c-.37 1.49-2.662.735-3.405.55l.654-2.64c.744.18 3.137.524 2.75 2.084v.006z")
            )
        ),
        QrSvgIconDef(
            key = "GOOGLEMAPS",
            title = "Maps",
            category = QrSvgCategory.GENERAL,
            brandColor = 0xFFEA4335,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M19.527 4.799c1.212 2.608.937 5.678-.405 8.173-1.101 2.047-2.744 3.74-4.098 5.614-.619.858-1.244 1.75-1.669 2.727-.141.325-.263.658-.383.992-.121.333-.224.673-.34 1.008-.109.314-.236.684-.627.687h-.007c-.466-.001-.579-.53-.695-.887-.284-.874-.581-1.713-1.019-2.525-.51-.944-1.145-1.817-1.79-2.671L19.527 4.799zM8.545 7.705l-3.959 4.707c.724 1.54 1.821 2.863 2.871 4.18.247.31.494.622.737.936l4.984-5.925-.029.01c-1.741.601-3.691-.291-4.392-1.987a3.377 3.377 0 0 1-.209-.716c-.063-.437-.077-.761-.004-1.198l.001-.007zM5.492 3.149l-.003.004c-1.947 2.466-2.281 5.88-1.117 8.77l4.785-5.689-.058-.05-3.607-3.035zM14.661.436l-3.838 4.563a.295.295 0 0 1 .027-.01c1.6-.551 3.403.15 4.22 1.626.176.319.323.683.377 1.045.068.446.085.773.012 1.22l-.003.016 3.836-4.561A8.382 8.382 0 0 0 14.67.439l-.009-.003zM9.466 5.868L14.162.285l-.047-.012A8.31 8.31 0 0 0 11.986 0a8.439 8.439 0 0 0-6.169 2.766l-.016.018 3.665 3.084z")
            )
        ),
        QrSvgIconDef(
            key = "GOOGLEPLAY",
            title = "Play Store",
            category = QrSvgCategory.PAYMENTS,
            brandColor = 0xFF01875F,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M22.018 13.298l-3.919 2.218-3.515-3.493 3.543-3.521 3.891 2.202a1.49 1.49 0 0 1 0 2.594zM1.337.924a1.486 1.486 0 0 0-.112.568v21.017c0 .217.045.419.124.6l11.155-11.087L1.337.924zm12.207 10.065l3.258-3.238L3.45.195a1.466 1.466 0 0 0-.946-.179l11.04 10.973zm0 2.067l-11 10.933c.298.036.612-.016.906-.183l13.324-7.54-3.23-3.21z")
            )
        ),
        QrSvgIconDef(
            key = "APPLE",
            title = "Apple",
            category = QrSvgCategory.PAYMENTS,
            brandColor = 0xFF111827,
            filled = true,
            elements = listOf(
                SvgPrimitive.PathCmd("M12.152 6.896c-.948 0-2.415-1.078-3.96-1.04-2.04.027-3.91 1.183-4.961 3.014-2.117 3.675-.546 9.103 1.519 12.09 1.013 1.454 2.208 3.09 3.792 3.039 1.52-.065 2.09-.987 3.935-.987 1.831 0 2.35.987 3.96.948 1.637-.026 2.676-1.48 3.676-2.948 1.156-1.688 1.636-3.325 1.662-3.415-.039-.013-3.182-1.221-3.22-4.857-.026-3.04 2.48-4.494 2.597-4.559-1.429-2.09-3.623-2.324-4.39-2.376-2-.156-3.675 1.09-4.61 1.09zM15.53 3.83c.843-1.012 1.4-2.427 1.245-3.83-1.207.052-2.662.805-3.532 1.818-.78.896-1.454 2.338-1.273 3.714 1.338.104 2.715-.688 3.559-1.701")
            )
        ),
        QrSvgIconDef(
            key = "UPI",
            title = "UPI Pay",
            category = QrSvgCategory.PAYMENTS,
            brandColor = 0xFF059669,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M3.85 8.62a4 4 0 0 1 4.78-4.77 4 4 0 0 1 6.74 0 4 4 0 0 1 4.78 4.78 4 4 0 0 1 0 6.74 4 4 0 0 1-4.77 4.78 4 4 0 0 1-6.75 0 4 4 0 0 1-4.78-4.77 4 4 0 0 1 0-6.76"),
                SvgPrimitive.PathCmd("M8 8h8"),
                SvgPrimitive.PathCmd("M8 12h8"),
                SvgPrimitive.PathCmd("m13 17-5-1h1a4 4 0 0 0 0-8")
            )
        ),
        QrSvgIconDef(
            key = "LINK",
            title = "Link",
            category = QrSvgCategory.GENERAL,
            brandColor = 0xFF2563EB,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("m11 6 1.5-1.5a5 5 0 0 1 8.415 3.51A5 5 0 0 1 19.5 11.5L18 13"),
                SvgPrimitive.PathCmd("m13 18-1.5 1.5a5 5 0 0 1-8.415-3.51A5 5 0 0 1 4.5 12.5L6 11"),
                SvgPrimitive.PathCmd("m9 15 6-6")
            )
        ),
        QrSvgIconDef(
            key = "WIFI",
            title = "Wi-Fi",
            category = QrSvgCategory.GENERAL,
            brandColor = 0xFF6C47FF,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M12 20h.01"),
                SvgPrimitive.PathCmd("M2 8.82a15 15 0 0 1 20 0"),
                SvgPrimitive.PathCmd("M5 12.859a10 10 0 0 1 14 0"),
                SvgPrimitive.PathCmd("M8.5 16.429a5 5 0 0 1 7 0")
            )
        ),
        QrSvgIconDef(
            key = "MAP_PIN",
            title = "Location",
            category = QrSvgCategory.GENERAL,
            brandColor = 0xFFEA580C,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0"),
                SvgPrimitive.CircleCmd(12f, 10f, 3f)
            )
        ),
        QrSvgIconDef(
            key = "PHONE",
            title = "Phone",
            category = QrSvgCategory.MESSAGING,
            brandColor = 0xFF0284C7,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M13.832 16.568a1 1 0 0 0 1.213-.303l.355-.465A2 2 0 0 1 17 15h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2A18 18 0 0 1 2 4a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v3a2 2 0 0 1-.8 1.6l-.468.351a1 1 0 0 0-.292 1.233 14 14 0 0 0 6.392 6.384")
            )
        ),
        QrSvgIconDef(
            key = "EMAIL",
            title = "Email",
            category = QrSvgCategory.MESSAGING,
            brandColor = 0xFFDC2626,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("m22 7-8.991 5.727a2 2 0 0 1-2.009 0L2 7"),
                SvgPrimitive.RectCmd(2f, 4f, 20f, 16f, 2f)
            )
        ),
        QrSvgIconDef(
            key = "SMS",
            title = "SMS",
            category = QrSvgCategory.MESSAGING,
            brandColor = 0xFF059669,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M2.992 16.342a2 2 0 0 1 .094 1.167l-1.065 3.29a1 1 0 0 0 1.236 1.168l3.413-.998a2 2 0 0 1 1.099.092 10 10 0 1 0-4.777-4.719")
            )
        ),
        QrSvgIconDef(
            key = "CALENDAR",
            title = "Event",
            category = QrSvgCategory.GENERAL,
            brandColor = 0xFFD97706,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M8 2v3"),
                SvgPrimitive.PathCmd("M16 2v3"),
                SvgPrimitive.RectCmd(3f, 3f, 18f, 18f, 2f),
                SvgPrimitive.PathCmd("M3 9h18")
            )
        ),
        QrSvgIconDef(
            key = "CONTACT",
            title = "Contact",
            category = QrSvgCategory.GENERAL,
            brandColor = 0xFFDB2777,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"),
                SvgPrimitive.CircleCmd(12f, 7f, 4f)
            )
        ),
        QrSvgIconDef(
            key = "VCARD",
            title = "vCard",
            category = QrSvgCategory.GENERAL,
            brandColor = 0xFF7C3AED,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M16 2v2"),
                SvgPrimitive.PathCmd("M17.915 21a6 6 0 1 0-12 0"),
                SvgPrimitive.PathCmd("M8 2v2"),
                SvgPrimitive.CircleCmd(12f, 11f, 4f),
                SvgPrimitive.RectCmd(3f, 3f, 18f, 18f, 2f)
            )
        ),
        QrSvgIconDef(
            key = "CODE",
            title = "Custom",
            category = QrSvgCategory.GENERAL,
            brandColor = 0xFFEA580C,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("m16 18 6-6-6-6"),
                SvgPrimitive.PathCmd("m8 6-6 6 6 6")
            )
        ),
        QrSvgIconDef(
            key = "HASH",
            title = "Number",
            category = QrSvgCategory.GENERAL,
            brandColor = 0xFF4338CA,
            filled = false,
            elements = listOf(
                SvgPrimitive.LineCmd(4f, 9f, 20f, 9f),
                SvgPrimitive.LineCmd(4f, 15f, 20f, 15f),
                SvgPrimitive.LineCmd(10f, 3f, 8f, 21f),
                SvgPrimitive.LineCmd(16f, 3f, 14f, 21f)
            )
        ),
        QrSvgIconDef(
            key = "TEXT",
            title = "Text",
            category = QrSvgCategory.GENERAL,
            brandColor = 0xFF475569,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M12 4v16"),
                SvgPrimitive.PathCmd("M4 7V5a1 1 0 0 1 1-1h14a1 1 0 0 1 1 1v2"),
                SvgPrimitive.PathCmd("M9 20h6")
            )
        ),
        QrSvgIconDef(
            key = "PDF",
            title = "PDF Doc",
            category = QrSvgCategory.PAYMENTS,
            brandColor = 0xFFDC2626,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M6 22a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h8a2.4 2.4 0 0 1 1.704.706l3.588 3.588A2.4 2.4 0 0 1 20 8v12a2 2 0 0 1-2 2z"),
                SvgPrimitive.PathCmd("M14 2v5a1 1 0 0 0 1 1h5"),
                SvgPrimitive.PathCmd("M10 9H8"),
                SvgPrimitive.PathCmd("M16 13H8"),
                SvgPrimitive.PathCmd("M16 17H8")
            )
        ),
        QrSvgIconDef(
            key = "VIDEO",
            title = "Video",
            category = QrSvgCategory.GENERAL,
            brandColor = 0xFF8B5CF6,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("m16 13 5.223 3.482a.5.5 0 0 0 .777-.416V7.87a.5.5 0 0 0-.752-.432L16 10.5"),
                SvgPrimitive.RectCmd(2f, 6f, 14f, 12f, 2f)
            )
        ),
        QrSvgIconDef(
            key = "IMAGE",
            title = "Photo",
            category = QrSvgCategory.GENERAL,
            brandColor = 0xFF0EA5E9,
            filled = false,
            elements = listOf(
                SvgPrimitive.RectCmd(3f, 3f, 18f, 18f, 2f),
                SvgPrimitive.CircleCmd(9f, 9f, 2f),
                SvgPrimitive.PathCmd("m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21")
            )
        ),
        QrSvgIconDef(
            key = "CLOCK",
            title = "Timer",
            category = QrSvgCategory.GENERAL,
            brandColor = 0xFFF97316,
            filled = false,
            elements = listOf(
                SvgPrimitive.CircleCmd(12f, 12f, 10f),
                SvgPrimitive.PathCmd("M12 6v6l4 2")
            )
        ),
        QrSvgIconDef(
            key = "SPARKLES",
            title = "Animated",
            category = QrSvgCategory.STYLE,
            brandColor = 0xFF7C3AED,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M11.017 2.814a1 1 0 0 1 1.966 0l1.051 5.558a2 2 0 0 0 1.594 1.594l5.558 1.051a1 1 0 0 1 0 1.966l-5.558 1.051a2 2 0 0 0-1.594 1.594l-1.051 5.558a1 1 0 0 1-1.966 0l-1.051-5.558a2 2 0 0 0-1.594-1.594l-5.558-1.051a1 1 0 0 1 0-1.966l5.558-1.051a2 2 0 0 0 1.594-1.594z"),
                SvgPrimitive.PathCmd("M20 2v4"),
                SvgPrimitive.PathCmd("M22 4h-4"),
                SvgPrimitive.CircleCmd(4f, 20f, 2f)
            )
        ),
        QrSvgIconDef(
            key = "SHAPES",
            title = "Shapes",
            category = QrSvgCategory.STYLE,
            brandColor = 0xFFEC4899,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M8.3 10a.7.7 0 0 1-.626-1.079L11.4 3a.7.7 0 0 1 1.198-.043L16.3 8.9a.7.7 0 0 1-.572 1.1Z"),
                SvgPrimitive.RectCmd(3f, 14f, 7f, 7f, 1f),
                SvgPrimitive.CircleCmd(17.5f, 17.5f, 3.5f)
            )
        ),
        QrSvgIconDef(
            key = "PALETTE",
            title = "Colors",
            category = QrSvgCategory.STYLE,
            brandColor = 0xFF0EA5E9,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M12 22a1 1 0 0 1 0-20 10 9 0 0 1 10 9 5 5 0 0 1-5 5h-2.25a1.75 1.75 0 0 0-1.4 2.8l.3.4a1.75 1.75 0 0 1-1.4 2.8z"),
                SvgPrimitive.CircleCmd(13.5f, 6.5f, .5f),
                SvgPrimitive.CircleCmd(17.5f, 10.5f, .5f),
                SvgPrimitive.CircleCmd(6.5f, 12.5f, .5f),
                SvgPrimitive.CircleCmd(8.5f, 7.5f, .5f)
            )
        ),
        QrSvgIconDef(
            key = "QR",
            title = "QR",
            category = QrSvgCategory.STYLE,
            brandColor = 0xFF4F46E5,
            filled = false,
            elements = listOf(
                SvgPrimitive.RectCmd(3f, 3f, 5f, 5f, 1f),
                SvgPrimitive.RectCmd(16f, 3f, 5f, 5f, 1f),
                SvgPrimitive.RectCmd(3f, 16f, 5f, 5f, 1f),
                SvgPrimitive.PathCmd("M21 16h-3a2 2 0 0 0-2 2v3"),
                SvgPrimitive.PathCmd("M21 21v.01"),
                SvgPrimitive.PathCmd("M12 7v3a2 2 0 0 1-2 2H7"),
                SvgPrimitive.PathCmd("M3 12h.01"),
                SvgPrimitive.PathCmd("M12 3h.01"),
                SvgPrimitive.PathCmd("M12 16v.01"),
                SvgPrimitive.PathCmd("M16 12h1"),
                SvgPrimitive.PathCmd("M21 12v.01"),
                SvgPrimitive.PathCmd("M12 21v-1")
            )
        ),
        QrSvgIconDef(
            key = "STAR",
            title = "Star",
            category = QrSvgCategory.STYLE,
            brandColor = 0xFFF59E0B,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.12 2.12 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904l-3.736 3.638a2.12 2.12 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.12 2.12 0 0 0-1.973 0L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.12 2.12 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.12 2.12 0 0 0 1.597-1.16z")
            )
        ),
        QrSvgIconDef(
            key = "HEART",
            title = "Heart",
            category = QrSvgCategory.STYLE,
            brandColor = 0xFFE11D48,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M2 9.5a5.5 5.5 0 0 1 9.591-3.676.56.56 0 0 0 .818 0A5.49 5.49 0 0 1 22 9.5c0 2.29-1.5 4-3 5.5l-5.492 5.313a2 2 0 0 1-3 .019L5 15c-1.5-1.5-3-3.2-3-5.5")
            )
        ),
        QrSvgIconDef(
            key = "COFFEE",
            title = "Cafe",
            category = QrSvgCategory.STYLE,
            brandColor = 0xFF78350F,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M10 2v2"),
                SvgPrimitive.PathCmd("M14 2v2"),
                SvgPrimitive.PathCmd("M16 8a1 1 0 0 1 1 1v8a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4V9a1 1 0 0 1 1-1h14a4 4 0 1 1 0 8h-1"),
                SvgPrimitive.PathCmd("M6 2v2")
            )
        ),
        QrSvgIconDef(
            key = "BAG",
            title = "Shop",
            category = QrSvgCategory.PAYMENTS,
            brandColor = 0xFF0D9488,
            filled = false,
            elements = listOf(
                SvgPrimitive.PathCmd("M16 10a4 4 0 0 1-8 0"),
                SvgPrimitive.PathCmd("M3.103 6.034h17.794"),
                SvgPrimitive.PathCmd("M3.4 5.467a2 2 0 0 0-.4 1.2V20a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6.667a2 2 0 0 0-.4-1.2l-2-2.667A2 2 0 0 0 17 2H7a2 2 0 0 0-1.6.8z")
            )
        )
    )

    private val byKey: Map<String, QrSvgIconDef> = all.associateBy { it.key.uppercase() }

    fun find(key: String?): QrSvgIconDef? {
        val clean = key?.trim()?.uppercase() ?: return null
        return when (clean) {
            "PAY" -> byKey["UPI"]
            "TWITTER" -> byKey["X"]
            "MAPS", "LOCATION" -> byKey["MAP_PIN"]
            "MAIL" -> byKey["EMAIL"]
            "CUSTOM_SHAPES" -> byKey["SHAPES"]
            else -> byKey[clean]
        }
    }

    fun forQrType(type: QrType): QrSvgIconDef = when (type) {
        QrType.URL -> byKey.getValue("LINK")
        QrType.TEXT -> byKey.getValue("TEXT")
        QrType.PHONE -> byKey.getValue("PHONE")
        QrType.SMS -> byKey.getValue("SMS")
        QrType.EMAIL -> byKey.getValue("EMAIL")
        QrType.WIFI -> byKey.getValue("WIFI")
        QrType.CONTACT -> byKey.getValue("CONTACT")
        QrType.LOCATION -> byKey.getValue("MAP_PIN")
        QrType.UPI -> byKey.getValue("UPI")
        QrType.WHATSAPP -> byKey.getValue("WHATSAPP")
        QrType.INSTAGRAM -> byKey.getValue("INSTAGRAM")
        QrType.YOUTUBE -> byKey.getValue("YOUTUBE")
        QrType.TELEGRAM -> byKey.getValue("TELEGRAM")
        QrType.CALENDAR -> byKey.getValue("CALENDAR")
        QrType.APP_LINK -> byKey.getValue("GOOGLEPLAY")
        QrType.BITCOIN -> byKey.getValue("BITCOIN")
        QrType.VCARD -> byKey.getValue("VCARD")
        QrType.PLAIN_NUMBER -> byKey.getValue("HASH")
        QrType.CUSTOM -> byKey.getValue("CODE")
    }
}
