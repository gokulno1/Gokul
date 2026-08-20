package com.example.model

import android.content.Context
import android.util.Size
import androidx.camera.core.ImageCapture
import androidx.camera.video.Quality

enum class PhotoResolution(val label: String, val subtitle: String, val size: Size?) {
    DEFAULT_4K("4K (Standard)", "3840x2160 • Balanced quality & size", Size(3840, 2160)),
    AUTO("Auto", "Best automated choice for lens", null)
}

enum class VideoResolution(val label: String, val subtitle: String, val quality: Quality) {
    UHD_4K("4K (UHD)", "3840x2160 • Ultra High Definition", Quality.UHD),
    FHD_1080P("1080p (FHD)", "1920x1080 • Standard Full HD", Quality.FHD),
    HD_720P("720p (HD)", "1280x720 • Smooth & compact", Quality.HD),
    SD_480P("480p (SD)", "640x480 • Small file size", Quality.SD),
    AUTO_HIGHEST("Auto (Highest)", "Best quality supported by camera", Quality.HIGHEST)
}

enum class VolumeKeyAction(val label: String, val description: String) {
    SHUTTER("Shutter / Record", "Volume keys trigger shutter or toggle recording"),
    ZOOM("Zoom In / Out", "Vol+ zooms in, Vol- zooms out smoothly"),
    SYSTEM("System Default", "Normal phone media volume adjustment")
}

enum class FlashMode(val label: String, val flashModeInt: Int) {
    OFF("Off", ImageCapture.FLASH_MODE_OFF),
    ON("On", ImageCapture.FLASH_MODE_ON),
    AUTO("Auto", ImageCapture.FLASH_MODE_AUTO),
    TORCH("Torch", -1)
}

enum class TimerOption(val seconds: Int, val label: String) {
    OFF(0, "Off"),
    THREE_SEC(3, "3s"),
    FIVE_SEC(5, "5s"),
    TEN_SEC(10, "10s")
}

data class CameraSettings(
    val photoResolution: PhotoResolution = PhotoResolution.AUTO,
    val videoResolution: VideoResolution = VideoResolution.FHD_1080P,
    val volumeKeyAction: VolumeKeyAction = VolumeKeyAction.SHUTTER,
    val isShutterSoundEnabled: Boolean = true,
    val isGridEnabled: Boolean = false,
    val isFaceAgeOverlayEnabled: Boolean = false,
    val detectionMode: DetectionMode = DetectionMode.FACES,
    val timerOption: TimerOption = TimerOption.OFF,
    val flashMode: FlashMode = FlashMode.AUTO,
    val isAudioEnabledInVideo: Boolean = true
)

class CameraSettingsManager(context: Context) {
    private val prefs = context.getSharedPreferences("smart_camera_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): CameraSettings {
        val photoResName = prefs.getString("photo_resolution", PhotoResolution.AUTO.name)
        val videoResName = prefs.getString("video_resolution", VideoResolution.FHD_1080P.name)
        val volumeKeyName = prefs.getString("volume_key_action", VolumeKeyAction.SHUTTER.name)
        val flashModeName = prefs.getString("flash_mode", FlashMode.AUTO.name)
        val detectionModeName = prefs.getString("detection_mode", DetectionMode.FACES.name)
        val timerSeconds = prefs.getInt("timer_seconds", 0)

        val photoResolution = try {
            PhotoResolution.valueOf(photoResName ?: PhotoResolution.AUTO.name)
        } catch (_: Exception) {
            PhotoResolution.AUTO
        }

        val videoResolution = try {
            VideoResolution.valueOf(videoResName ?: VideoResolution.FHD_1080P.name)
        } catch (_: Exception) {
            VideoResolution.FHD_1080P
        }

        val volumeKeyAction = try {
            VolumeKeyAction.valueOf(volumeKeyName ?: VolumeKeyAction.SHUTTER.name)
        } catch (_: Exception) {
            VolumeKeyAction.SHUTTER
        }

        val flashMode = try {
            FlashMode.valueOf(flashModeName ?: FlashMode.AUTO.name)
        } catch (_: Exception) {
            FlashMode.AUTO
        }

        val detectionMode = try {
            DetectionMode.valueOf(detectionModeName ?: DetectionMode.FACES.name)
        } catch (_: Exception) {
            DetectionMode.FACES
        }

        val timerOption = TimerOption.entries.find { it.seconds == timerSeconds } ?: TimerOption.OFF

        return CameraSettings(
            photoResolution = photoResolution,
            videoResolution = videoResolution,
            volumeKeyAction = volumeKeyAction,
            isShutterSoundEnabled = prefs.getBoolean("shutter_sound", true),
            isGridEnabled = prefs.getBoolean("grid_enabled", false),
            isFaceAgeOverlayEnabled = prefs.getBoolean("face_age_overlay", false),
            detectionMode = detectionMode,
            timerOption = timerOption,
            flashMode = flashMode,
            isAudioEnabledInVideo = prefs.getBoolean("audio_in_video", true)
        )
    }

    fun saveSettings(settings: CameraSettings) {
        prefs.edit().apply {
            putString("photo_resolution", settings.photoResolution.name)
            putString("video_resolution", settings.videoResolution.name)
            putString("volume_key_action", settings.volumeKeyAction.name)
            putBoolean("shutter_sound", settings.isShutterSoundEnabled)
            putBoolean("grid_enabled", settings.isGridEnabled)
            putBoolean("face_age_overlay", settings.isFaceAgeOverlayEnabled)
            putString("detection_mode", settings.detectionMode.name)
            putInt("timer_seconds", settings.timerOption.seconds)
            putString("flash_mode", settings.flashMode.name)
            putBoolean("audio_in_video", settings.isAudioEnabledInVideo)
            apply()
        }
    }
}
