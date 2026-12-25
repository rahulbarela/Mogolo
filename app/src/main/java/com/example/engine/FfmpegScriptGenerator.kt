package com.example.engine

import com.example.data.model.BlockerOption
import com.example.data.model.StudioCatalog
import com.example.data.model.VideoEditConfig
import java.util.Locale

object FfmpegScriptGenerator {

    val termuxSetupCommand: String = """
        apt update -y
        apt upgrade -y
        pkg update -y
        pkg upgrade -y
        pkg install ffmpeg -y
        termux-setup-storage
        cd /sdcard/SafeCutStudio/
    """.trimIndent()

    fun generateFullScreenCommand(config: VideoEditConfig): String {
        val inputName = config.selectedVideos.firstOrNull()?.displayName ?: "v.mp4"
        val bgmFile = when {
            config.customMusic != null -> config.customMusic.displayName
            config.bundledMusic != null -> "${config.bundledMusic.id}.mp4"
            else -> "bgm_piano_calm.mp4"
        }
        val speed = String.format(Locale.US, "%.2f", config.audioSpeed)
        val bitrate = when (config.exportQuality.height) {
            1080 -> "2800k"
            720 -> "1800k"
            else -> "1550k"
        }
        val videoFilter = if (config.subtleMotionEffect) {
            "[0:v]scale=iw:ih[v2];[1:v]crop=in_w/2:in_h/2:(in_w-out_w)/2+((in_w-out_w)/2)*sin(t*0.5):(in_h-out_h)/2+((in_h-out_h)/2)*sin(t*0.2),boxblur=1:1,scale=iw*2:ih*2[v1];[v2][v1]overlay=1:enable='gte(mod(t,5),3)':x=0:y=0"
        } else {
            "[0:v]scale=iw:ih"
        }
        val audioFilter = if (config.audioSafeShape) {
            "[0:a]atempo=$speed,bass=frequency=200:gain=-90,volume=+20dB,aecho=1:0.6:2:0.4,bass=g=3:f=110:w=20,bass=g=10:f=500:w=20,bass=g=3:f=300:w=30,bass=g=10:f=110:w=20,bass=g=20:f=110:w=40,firequalizer=gain_entry='entry(0,-23);entry(250,-11.5);entry(6000,0);entry(12000,8);entry(16000,16)',compand=attacks=7:decays=1:points=-90/-90 -70/-60 -15/-15 0/-10:soft-knee=1:volume=-70:gain=3,pan=stereo| FL < FL + 0.5*FC + 0.6*BL + 0.6*SL | FR < FR + 2*FC + 1*BR + 2*SR,highpass=f=300,lowpass=f=700,volume=6[a1];amovie=$bgmFile:loop=9999,volume=${String.format(Locale.US, "%.2f", config.musicVolume)}[a2];[a1][a2]amix=duration=shortest"
        } else {
            "[0:a]atempo=$speed[a1];amovie=$bgmFile:loop=9999,volume=${String.format(Locale.US, "%.2f", config.musicVolume)}[a2];[a1][a2]amix=duration=shortest"
        }
        val metadataFlags = if (config.stripMetadata) {
            """-metadata title="" -metadata artist="" -metadata album_artist="" -metadata album="" -metadata date="" -metadata track="" -metadata genre="" -metadata publisher="" -metadata encoded_by="" -metadata copyright="" -metadata composer="" -metadata performer="" -metadata TIT1="" -metadata TIT3="" -metadata disc="" -metadata TKEY="" -metadata TBPM="" -metadata language="eng" -metadata encoder="" """
        } else {
            ""
        }
        return "cd /sdcard/SafeCutStudio/; ffmpeg -y -i \"input/$inputName\" -ss 4 -i \"input/$inputName\" -filter_complex \"$videoFilter;$audioFilter\" -vcodec libx264 -pix_fmt yuv420p -r 30 -g 60 -b:v $bitrate -shortest -acodec aac -b:a 128k -ar 44100 $metadataFlags-threads 0 -preset ultrafast -crf 30 \"output/SafeCut_FullScreen.mp4\""
    }

    fun generateHalfScreenCommand(config: VideoEditConfig): String {
        val inputName = config.selectedVideos.firstOrNull()?.displayName ?: "v.mp4"
        val template = StudioCatalog.templateById(config.selectedTemplateId)
        val bgmFile = when {
            config.customMusic != null -> config.customMusic.displayName
            config.bundledMusic != null -> "${config.bundledMusic.id}.mp4"
            else -> "bgm_piano_calm.mp4"
        }
        val blockerFile = when (config.blockerOption) {
            BlockerOption.ONE -> "blocker_cta_one.mp4"
            BlockerOption.TWO -> "blocker_slate_two.mp4"
            BlockerOption.THREE -> "blocker_slate_three.mp4"
            BlockerOption.NONE -> "blocker.mp4"
        }
        val personalFile = config.personalVideo?.displayName ?: "myvideo.mp4"
        val bgVideo = if (template.id == "retro_grid") "template_retro_grid.mp4" else "ibg.mp4"
        val speed = String.format(Locale.US, "%.2f", config.audioSpeed)

        return "cd /sdcard/SafeCutStudio/; ffmpeg -y -i \"input/$inputName\" -i \"$blockerFile\" -i \"$personalFile\" -filter_complex \"[0:v]crop=iw/3:ih/3:(iw-out_w)/2+((iw-out_w)/2)*sin(t*0.5):(ih-out_h)/2+((ih-out_h)/2)*sin(t*0.2),boxblur=1:1,scale=iw*3:ih*3[v1];[0:v]crop=iw/1.5:ih/1.5,scale=392x315,setpts=PTS/1[v2];[v2][v1]overlay=1:enable='gte(mod(t,5),2)':x=0:y=0,setsar=1:1[vmain];movie=$bgVideo:loop=999,setpts=N/(FRAME_RATE*TB)[bg];[bg][vmain]overlay=shortest=1:x=2:y=107,setsar=1:1[vmain2];[1:v]scale=854x480,setsar=1:1[vblock];[2:v]scale=854x480,setsar=1:1[vgam];[0:a]atempo=$speed,bass=frequency=200:gain=-90,volume=+20dB,aecho=1:0.6:2:0.4,firequalizer=gain_entry='entry(0,-23);entry(250,-11.5);entry(6000,0);entry(12000,8);entry(16000,16)',compand=attacks=7:decays=1:points=-90/-90 -70/-60 -15/-15 0/-10:soft-knee=1:volume=-70:gain=3,highpass=f=300,lowpass=f=700,volume=6[a1];amovie=$bgmFile:loop=9999,volume=${String.format(Locale.US, "%.2f", config.musicVolume)}[a2];[a1][a2]amix=duration=shortest[amain];[vmain2][amain][vblock][1:a][vgam][2:a]concat=n=3:v=1:a=1\" -vcodec libx264 -pix_fmt yuv420p -r 30 -g 60 -b:v 1000k -shortest -acodec aac -b:a 128k -ar 44100 -threads 0 \"output/SafeCut_HalfScreen_${template.id}.mp4\""
    }
}
