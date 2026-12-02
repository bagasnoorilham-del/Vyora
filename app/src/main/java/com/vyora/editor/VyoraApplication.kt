package com.vyora.editor

import android.app.Application
import androidx.media3.common.util.UnstableApi
import com.vyora.editor.data.db.VyoraDatabase
import com.vyora.editor.engine.audio.AudioAnalysisEngine
import com.vyora.editor.engine.billing.EntitlementManager
import com.vyora.editor.engine.effects.EffectsEngine
import com.vyora.editor.engine.export.ExportEngine
import com.vyora.editor.engine.jj.JJStudioEngine
import com.vyora.editor.engine.media.MediaImportManager
import com.vyora.editor.engine.preset.PresetManager
import com.vyora.editor.engine.project.ProjectManager

@UnstableApi
class VyoraApplication : Application() {

    lateinit var database: VyoraDatabase
        private set
    lateinit var projectManager: ProjectManager
        private set
    lateinit var presetManager: PresetManager
        private set
    lateinit var mediaImportManager: MediaImportManager
        private set
    lateinit var audioAnalysisEngine: AudioAnalysisEngine
        private set
    lateinit var effectsEngine: EffectsEngine
        private set
    lateinit var exportEngine: ExportEngine
        private set
    lateinit var jjStudioEngine: JJStudioEngine
        private set
    lateinit var entitlementManager: EntitlementManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = VyoraDatabase.getInstance(this)
        projectManager = ProjectManager(this, database.projectDao())
        presetManager = PresetManager(this, database.presetDao())
        mediaImportManager = MediaImportManager(this)
        audioAnalysisEngine = AudioAnalysisEngine(this)
        effectsEngine = EffectsEngine()
        exportEngine = ExportEngine(this, effectsEngine, database.exportHistoryDao())
        jjStudioEngine = JJStudioEngine()
        entitlementManager = EntitlementManager(this).apply { connect() }
    }
}
