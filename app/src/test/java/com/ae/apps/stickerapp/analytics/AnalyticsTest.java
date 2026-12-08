package com.ae.apps.stickerapp.analytics;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.content.res.Resources;

import com.google.firebase.analytics.FirebaseAnalytics;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AnalyticsTest {

    @Mock
    private Context mockContext;

    @Mock
    private Resources mockResources;

    @Mock
    private FirebaseAnalytics mockFirebaseAnalytics;

    private MockedStatic<FirebaseAnalytics> firebaseAnalyticsStatic;

    @BeforeEach
    void setUp() {
        // Analytics reads FirebaseAnalytics.getInstance() and a few string resources on creation
        firebaseAnalyticsStatic = mockStatic(FirebaseAnalytics.class);
        firebaseAnalyticsStatic.when(() -> FirebaseAnalytics.getInstance(any(Context.class)))
                .thenReturn(mockFirebaseAnalytics);
        when(mockContext.getResources()).thenReturn(mockResources);
        when(mockResources.getString(anyInt())).thenReturn("value");
    }

    @AfterEach
    void tearDown() {
        firebaseAnalyticsStatic.close();
    }

    @Test
    void getInstance_returnsTheSameNonNullInstance() {
        Analytics first = Analytics.getInstance(mockContext);
        Analytics second = Analytics.getInstance(mockContext);

        assertNotNull(first, "Instance should not be null");
        assertSame(first, second, "Analytics should be a singleton");
    }
}
