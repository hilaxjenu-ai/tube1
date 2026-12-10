package com.github.hilaxtube.repo

import com.github.hilaxtube.api.RetrofitInstance
import com.github.hilaxtube.api.SubscriptionHelper
import com.github.hilaxtube.api.SubscriptionHelper.GET_SUBSCRIPTIONS_LIMIT
import com.github.hilaxtube.api.obj.StreamItem

class PipedNoAccountFeedRepository : FeedRepository {
    override suspend fun getFeed(
        forceRefresh: Boolean,
        onProgressUpdate: (FeedProgress) -> Unit
    ): List<StreamItem> {
        val channelIds = SubscriptionHelper.getSubscriptionChannelIds()

        return when {
            channelIds.size > GET_SUBSCRIPTIONS_LIMIT ->
                RetrofitInstance.authApi
                    .getUnauthenticatedFeed(channelIds)

            else -> RetrofitInstance.authApi.getUnauthenticatedFeed(
                channelIds.joinToString(",")
            )
        }
    }
}