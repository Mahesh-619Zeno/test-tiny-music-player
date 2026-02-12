package com.martinmimigames.tinymusicplayer;

import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;

import java.io.IOException;

/**
 * Lightweight audio player that handles playback in a separate thread.
 */
class AudioPlayer extends Thread implements MediaPlayer.OnCompletionListener {

    private final Service service;
    private final MediaPlayer mediaPlayer;

    /**
     * Initialize an AudioPlayer.
     *
     * @param service       the service initializing this player
     * @param audioLocation the URI of the audio file
     * @throws IllegalArgumentException if media player requires cookies (unsupported)
     * @throws IllegalStateException    if media player is in an invalid state
     * @throws SecurityException        if audio is protected and cannot be accessed
     * @throws IOException              if the audio file cannot be read
     */
    public AudioPlayer(Service service, Uri audioLocation) throws IllegalArgumentException, IllegalStateException, SecurityException, IOException {
        this.service = service;
        this.mediaPlayer = new MediaPlayer();

        // Set data source
        mediaPlayer.setDataSource(service, audioLocation);

        // Configure audio attributes or stream type based on API level
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            mediaPlayer.setAudioAttributes(
                new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            );
        } else {
            mediaPlayer.setAudioStreamType(AudioManager.STREAM_MUSIC);
        }

        mediaPlayer.setLooping(false);
        mediaPlayer.setOnCompletionListener(this);
    }

    @Override
    public void run() {
        try {
            mediaPlayer.prepare();
            service.setState(true, false);
        } catch (IllegalStateException e) {
            Exceptions.throwError(service, Exceptions.IllegalState);
        } catch (IOException e) {
            Exceptions.throwError(service, Exceptions.IO);
        }
    }

    /**
     * Check if audio is currently playing.
     *
     * @return true if playing, false otherwise
     */
    public boolean isPlaying() {
        return mediaPlayer.isPlaying();
    }

    /**
     * Check if audio is looping. Returns false on < Android Cupcake (SDK 3).
     *
     * @return true if looping, false otherwise
     */
    public boolean isLooping() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.CUPCAKE && mediaPlayer.isLooping();
    }

    /**
     * Set playback state and looping.
     *
     * @param playing whether audio should play
     * @param looping whether audio should loop
     */
    void setState(boolean playing, boolean looping) {
        if (playing) {
            mediaPlayer.start();
        } else {
            mediaPlayer.pause();
        }
        mediaPlayer.setLooping(looping);
    }

    /**
     * Called when playback completes.
     *
     * @param mp the MediaPlayer instance
     */
    @Override
    public void onCompletion(MediaPlayer mp) {
        service.stopSelf();
    }

    /**
     * Release resources and interrupt thread.
     */
    @Override
    public void interrupt() {
        try {
            mediaPlayer.release();
        } catch (Exception e) {
            // Ignore any exception during release
        }
        super.interrupt();
    }
}
