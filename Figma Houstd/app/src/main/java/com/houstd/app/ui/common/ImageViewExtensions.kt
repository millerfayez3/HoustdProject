package com.houstd.app.ui.common

import android.net.Uri
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.houstd.app.data.model.Property

fun ImageView.loadLocalImage(uriString: String?, fallbackRes: Int) {
    if (uriString.isNullOrBlank()) {
        setImageResource(fallbackRes)
        return
    }
    Glide.with(context)
        .load(uriString)
        .placeholder(fallbackRes)
        .error(fallbackRes)
        .centerCrop()
        .into(this)
}

fun ImageView.loadPropertyThumb(property: Property, fallbackRes: Int) {
    val remote = property.thumbnailUrl
    if (!remote.isNullOrBlank()) {
        Glide.with(context)
            .load(remote)
            .placeholder(fallbackRes)
            .error(fallbackRes)
            .centerCrop()
            .into(this)
    } else {
        setImageResource(fallbackRes)
    }
}

fun ImageView.loadNetworkImage(url: String?, fallbackRes: Int? = null) {
    if (url.isNullOrBlank()) {
        if (fallbackRes != null) setImageResource(fallbackRes)
        return
    }
    var request = Glide.with(context).load(url)
    if (fallbackRes != null) {
        request = request.placeholder(fallbackRes).error(fallbackRes)
    }
    request.into(this)
}

