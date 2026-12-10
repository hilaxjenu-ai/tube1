package com.github.hilaxtube.repo

import com.github.hilaxtube.api.RetrofitInstance
import com.github.hilaxtube.api.obj.StreamItem
import com.github.hilaxtube.helpers.PreferenceHelper

class PipedAccountFeedRepository : FeedRepository {
    override suspend fun getFeed(
        forceRefresh: Boolean,
        onProgressUpdate: (FeedProgress) -> Unit
    ): List<StreamItem> {
        val token = PreferenceHelper.getToken()

        return RetrofitInstance.authApi.getFeed(token)
    }
}