package com.ae.apps.stickerapp.analytics

import android.content.Context
import android.content.res.Resources
import com.google.firebase.analytics.FirebaseAnalytics
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.MockedStatic
import org.mockito.Mockito.mockStatic
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock

class AnalyticsTest {

    private val resources: Resources = mock { on { getString(any()) } doReturn "value" }
    private val context: Context = mock { on { resources } doReturn resources }
    private lateinit var firebaseAnalyticsStatic: MockedStatic<FirebaseAnalytics>

    @BeforeEach
    fun setUp() {
        // Analytics reads FirebaseAnalytics.getInstance() and a few string resources on creation
        firebaseAnalyticsStatic = mockStatic(FirebaseAnalytics::class.java)
        firebaseAnalyticsStatic.`when`<FirebaseAnalytics> { FirebaseAnalytics.getInstance(any()) }
            .thenReturn(mock())
    }

    @AfterEach
    fun tearDown() {
        firebaseAnalyticsStatic.close()
    }

    @Test
    fun `getInstance returns the same instance`() {
        assertSame(Analytics.getInstance(context), Analytics.getInstance(context))
    }
}
