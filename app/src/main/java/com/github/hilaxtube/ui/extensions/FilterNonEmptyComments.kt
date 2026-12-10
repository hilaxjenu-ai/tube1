package com.github.hilaxtube.ui.extensions

import com.github.hilaxtube.api.obj.Comment

fun List<Comment>.filterNonEmptyComments(): List<Comment> {
    return filter { !it.commentText.isNullOrEmpty() }
}
