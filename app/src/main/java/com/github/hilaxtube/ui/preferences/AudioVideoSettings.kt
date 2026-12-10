package com.github.hilaxtube.ui.preferences

import android.os.Bundle
import com.github.hilaxtube.R
import com.github.hilaxtube.ui.base.BasePreferenceFragment

class AudioVideoSettings : BasePreferenceFragment() {

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.audio_video_settings, rootKey)
    }
}
