package com.nowandthen.ui.navigation

import java.net.URLDecoder
import java.net.URLEncoder

object NavRoutes {
    const val HOME = "home"
    const val CAMERA = "camera/{overlayUri}"
    const val EDITOR = "editor/{baseUri}/{overlayUri}"

    fun camera(overlayUri: String): String {
        return "camera/${URLEncoder.encode(overlayUri, "UTF-8")}"
    }

    fun editor(baseUri: String, overlayUri: String): String {
        return "editor/${URLEncoder.encode(baseUri, "UTF-8")}/${URLEncoder.encode(overlayUri, "UTF-8")}"
    }

    fun decodeArg(encoded: String): String {
        return URLDecoder.decode(encoded, "UTF-8")
    }
}
