package com.github.hilaxtube.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.github.hilaxtube.R
import com.github.hilaxtube.api.TrendingCategory
import com.github.hilaxtube.api.obj.StreamItem
import com.github.hilaxtube.databinding.FragmentHomeBinding
import com.github.hilaxtube.helpers.PreferenceHelper
import com.github.hilaxtube.ui.activities.SettingsActivity
import com.github.hilaxtube.ui.adapters.VideosAdapter
import com.github.hilaxtube.ui.models.HomeViewModel
import com.github.hilaxtube.ui.models.SubscriptionsViewModel
import com.github.hilaxtube.ui.models.TrendsViewModel
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar

/**
 * Home screen as a single video feed. The chips at the top switch which source the feed shows:
 * trending videos, the subscriptions feed or the continue-watching list.
 */
class HomeFragment : Fragment(R.layout.fragment_home) {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val homeViewModel: HomeViewModel by activityViewModels()
    private val subscriptionsViewModel: SubscriptionsViewModel by activityViewModels()
    private val trendsViewModel: TrendsViewModel by activityViewModels()

    private val videosAdapter = VideosAdapter()

    private enum class Source { TRENDING, SUBSCRIPTIONS, WATCHING }

    private var selectedSource = Source.TRENDING
    private val sourceItems = mutableMapOf<Source, List<StreamItem>>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentHomeBinding.bind(view)
        super.onViewCreated(view, savedInstanceState)

        binding.feedRV.adapter = videosAdapter
        setupSourceChips()

        with(homeViewModel) {
            trending.observe(viewLifecycleOwner, ::showTrending)
            feed.observe(viewLifecycleOwner, ::showFeed)
            continueWatching.observe(viewLifecycleOwner, ::showContinueWatching)
            isLoading.observe(viewLifecycleOwner, ::updateLoading)
        }

        binding.refresh.setOnRefreshListener {
            binding.refresh.isRefreshing = true
            fetchHomeFeed()
        }

        binding.refreshButton.setOnClickListener {
            fetchHomeFeed()
        }

        binding.changeInstance.setOnClickListener {
            redirectToIntentSettings()
        }
    }

    override fun onResume() {
        super.onResume()

        // Avoid re-fetching when re-entering the screen if it was loaded successfully, except when
        // the value of trending region has changed
        val isTrendingRegionChanged = homeViewModel.trending.value?.let {
            it.second.region != PreferenceHelper.getTrendingRegion(requireContext())
        } == true

        if (homeViewModel.loadedSuccessfully.value == false || isTrendingRegionChanged) {
            fetchHomeFeed()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupSourceChips() {
        val sources = listOf(
            Source.TRENDING to R.string.trending,
            Source.SUBSCRIPTIONS to R.string.subscriptions,
            Source.WATCHING to R.string.continue_watching
        )

        sources.forEach { (source, titleRes) ->
            val chip = layoutInflater.inflate(R.layout.filter_chip, binding.sourceChips, false) as Chip
            chip.id = View.generateViewId()
            chip.setText(titleRes)
            chip.isChecked = source == selectedSource
            chip.setOnClickListener {
                selectedSource = source
                renderSelectedSource()
            }
            binding.sourceChips.addView(chip)
        }
    }

    private fun fetchHomeFeed() {
        binding.nothingHere.isVisible = false
        val defaultItems = resources.getStringArray(R.array.homeTabItemsValues)
        val visibleItems = PreferenceHelper.getStringSet(
            com.github.hilaxtube.constants.PreferenceKeys.HOME_TAB_CONTENT,
            defaultItems.toSet()
        )

        homeViewModel.loadHomeFeed(
            context = requireContext(),
            subscriptionsViewModel = subscriptionsViewModel,
            visibleItems = visibleItems,
            onUnusualLoadTime = ::showChangeInstanceSnackBar
        )
    }

    private fun showTrending(trends: Pair<TrendingCategory, TrendsViewModel.TrendingStreams>?) {
        if (trends == null) return
        val (category, trendingStreams) = trends

        // cache the loaded trends in the [TrendsViewModel] so that the trends don't need to be
        // reloaded there
        val region = PreferenceHelper.getTrendingRegion(requireContext())
        trendsViewModel.setStreamsForCategory(
            category,
            TrendsViewModel.TrendingStreams(region, trendingStreams.streams)
        )

        sourceItems[Source.TRENDING] = trendingStreams.streams.take(30)
        renderSelectedSource()
    }

    private fun showFeed(streamItems: List<StreamItem>?) {
        if (streamItems == null) return

        sourceItems[Source.SUBSCRIPTIONS] = streamItems.take(30)
        renderSelectedSource()
    }

    private fun showContinueWatching(unwatchedVideos: List<StreamItem>?) {
        if (unwatchedVideos == null) return

        sourceItems[Source.WATCHING] = unwatchedVideos
        renderSelectedSource()
    }

    private fun renderSelectedSource() {
        videosAdapter.submitList(sourceItems[selectedSource].orEmpty())
    }

    private fun updateLoading(isLoading: Boolean) {
        if (isLoading) {
            showLoading()
        } else {
            hideLoading()
        }
    }

    private fun showLoading() {
        binding.progress.isVisible = !binding.refresh.isRefreshing
        binding.nothingHere.isVisible = false
        binding.feedRV.alpha = 0.3f
    }

    private fun hideLoading() {
        binding.progress.isVisible = false
        binding.refresh.isRefreshing = false

        val hasContent = homeViewModel.loadedSuccessfully.value == true
        if (hasContent) {
            showContent()
        } else {
            showNothingHere()
        }
        binding.feedRV.alpha = 1.0f
    }

    private fun showNothingHere() {
        binding.nothingHere.isVisible = true
        binding.feedRV.isVisible = false
    }

    private fun showContent() {
        binding.nothingHere.isVisible = false
        binding.feedRV.isVisible = true
    }

    private fun showChangeInstanceSnackBar() {
        val root = _binding?.root ?: return
        Snackbar
            .make(root, R.string.suggest_change_instance, Snackbar.LENGTH_LONG)
            .apply {
                setAction(R.string.change) {
                    redirectToIntentSettings()
                }
                show()
            }
    }

    private fun redirectToIntentSettings() {
        val settingsIntent = Intent(context, SettingsActivity::class.java).apply {
            putExtra(SettingsActivity.REDIRECT_KEY, SettingsActivity.REDIRECT_TO_INTENT_SETTINGS)
        }
        startActivity(settingsIntent)
    }
}
