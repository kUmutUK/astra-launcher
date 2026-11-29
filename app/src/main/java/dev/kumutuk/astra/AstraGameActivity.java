package dev.kumutuk.astra;

import com.google.androidgamesdk.GameActivity;

/**
 * Minimal Android startup host required by GameActivity.
 *
 * The launcher UI, state, and application logic are implemented in Rust.
 */
public final class AstraGameActivity extends GameActivity {
    static {
        System.loadLibrary("astra_launcher");
    }
}
