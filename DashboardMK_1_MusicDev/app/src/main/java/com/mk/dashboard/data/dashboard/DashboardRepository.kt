package com.mk.dashboard.data.dashboard

import androidx.room.withTransaction
import com.mk.dashboard.core.layout.ActiveLayout
import com.mk.dashboard.core.layout.DashboardProfile
import com.mk.dashboard.core.layout.DefaultLayouts
import com.mk.dashboard.core.layout.GridRect
import com.mk.dashboard.core.layout.WidgetInstance
import com.mk.dashboard.data.db.AppDatabase
import com.mk.dashboard.data.db.DashboardProfileEntity
import com.mk.dashboard.data.db.WidgetEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Loads dashboard layouts from Room. Creates the factory "Default" profile on first launch. */
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardRepository(private val db: AppDatabase) {
    private val dao = db.dashboardDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Shown for the first frames, before the database answers: identical to the seeded default. */
    val fallback = ActiveLayout(
        DashboardProfile(-1, "Default", true, 1),
        DefaultLayouts.cluster(-1)
    )

    init { scope.launch { ensureSeeded() } }

    private suspend fun ensureSeeded() {
        db.withTransaction {
            if (dao.profileCount() == 0) {
                val id = dao.insertProfile(DashboardProfileEntity(name = "Default", isDefault = true))
                dao.insertWidgets(DefaultLayouts.cluster(id).map { it.toEntity() })
            }
        }
    }

    /** Profile picked for this session (null = use the default profile). Not persisted: restart loads the default. */
    private val selectedId = MutableStateFlow<Long?>(null)

    val profiles: Flow<List<DashboardProfile>> = dao.observeProfiles().map { list -> list.map { it.toModel() } }

    /** The selected (or default) profile and its widgets; updates live when the database changes. */
    val activeLayout: Flow<ActiveLayout> = combine(dao.observeProfiles(), selectedId) { profiles, sel ->
        profiles.firstOrNull { it.id == sel } ?: profiles.firstOrNull { it.isDefault } ?: profiles.firstOrNull()
    }.flatMapLatest { p ->
        if (p == null) flowOf(fallback)
        else dao.observeWidgets(p.id).map { ws -> ActiveLayout(p.toModel(), ws.map { it.toModel() }) }
    }

    fun select(profileId: Long?) { selectedId.value = profileId }

    // ---- widgets ----
    suspend fun updateWidget(w: WidgetInstance) { if (w.id > 0) dao.updateWidget(w.toEntity()) }

    suspend fun addWidget(profileId: Long, page: Int, typeId: String, rect: GridRect, config: Map<String, String>): Long =
        dao.insertWidget(
            WidgetInstance(0, profileId, page, typeId, rect, config).toEntity()
        )

    suspend fun deleteWidget(id: Long) { if (id > 0) dao.deleteWidgetById(id) }

    // ---- profiles ----
    /** New dashboard: a copy of the factory layout, or an empty one. */
    suspend fun createProfile(name: String, blank: Boolean): Long = db.withTransaction {
        val id = dao.insertProfile(DashboardProfileEntity(name = name.trim().ifEmpty { "Dashboard" }, sortOrder = dao.maxSortOrder() + 1))
        if (!blank) dao.insertWidgets(DefaultLayouts.cluster(id).map { it.toEntity() })
        id
    }

    suspend fun renameProfile(id: Long, name: String) {
        val p = dao.getProfile(id) ?: return
        val n = name.trim()
        if (n.isNotEmpty()) dao.updateProfile(p.copy(name = n))
    }

    suspend fun duplicateProfile(id: Long): Long = db.withTransaction {
        val src = dao.getProfile(id) ?: return@withTransaction -1L
        val newId = dao.insertProfile(
            src.copy(id = 0, name = "${src.name} copy", isDefault = false, sortOrder = dao.maxSortOrder() + 1,
                createdAt = System.currentTimeMillis())
        )
        dao.insertWidgets(dao.widgetsOnce(id).map { it.copy(id = 0, profileId = newId) })
        newId
    }

    /** Refuses to delete the last remaining dashboard. Returns whether it was deleted. */
    suspend fun deleteProfile(id: Long): Boolean = db.withTransaction {
        if (dao.profileCount() <= 1) return@withTransaction false
        val wasDefault = dao.getProfile(id)?.isDefault == true
        dao.deleteProfile(id)
        if (wasDefault) dao.firstProfileId()?.let { dao.setDefault(it) }
        if (selectedId.value == id) selectedId.value = null
        true
    }

    suspend fun setDefault(id: Long) { dao.setDefault(id) }
}

internal fun DashboardProfileEntity.toModel() = DashboardProfile(id, name, isDefault, pageCount)

internal fun WidgetEntity.toModel() = WidgetInstance(
    id = id, profileId = profileId, page = page, typeId = typeId,
    rect = GridRect(col, row, colSpan, rowSpan), config = ConfigCodec.decode(configJson)
)

internal fun WidgetInstance.toEntity() = WidgetEntity(
    id = if (id < 0) 0 else id, profileId = profileId, page = page, typeId = typeId,
    col = rect.col, row = rect.row, colSpan = rect.colSpan, rowSpan = rect.rowSpan,
    configJson = ConfigCodec.encode(config)
)
