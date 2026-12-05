package com.example.data.repository

import com.example.data.db.MaintenanceDao
import com.example.data.db.MaintenanceEquipmentEntity
import com.example.data.db.MaintenanceMeasurementEntity
import com.example.data.db.MaintenancePlanEntity
import com.example.data.db.MaintenanceWorkOrderEntity
import com.example.domain.maintenance.MaintenancePeriodType
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

data class MaintenanceChecklistItem(
    val text: String,
    val checked: Boolean
)

class MaintenanceRepository(
    private val maintenanceDao: MaintenanceDao
) {
    fun resolveOwnerUid(rawUid: String?): String =
        rawUid?.trim()?.takeIf { it.isNotEmpty() } ?: GUEST_OWNER_UID

    fun observeEquipment(rawUid: String?): Flow<List<MaintenanceEquipmentEntity>> =
        maintenanceDao.observeEquipment(resolveOwnerUid(rawUid))

    fun observePlans(rawUid: String?): Flow<List<MaintenancePlanEntity>> =
        maintenanceDao.observePlans(resolveOwnerUid(rawUid))

    fun observeMeasurements(rawUid: String?): Flow<List<MaintenanceMeasurementEntity>> =
        maintenanceDao.observeMeasurements(resolveOwnerUid(rawUid))

    fun observeWorkOrders(rawUid: String?): Flow<List<MaintenanceWorkOrderEntity>> =
        maintenanceDao.observeWorkOrders(resolveOwnerUid(rawUid))

    suspend fun getPlansSnapshot(rawUid: String?): List<MaintenancePlanEntity> =
        maintenanceDao.getPlansSnapshot(resolveOwnerUid(rawUid))

    suspend fun saveEquipment(rawUid: String?, item: MaintenanceEquipmentEntity): Long {
        val scoped = item.copy(
            ownerUid = resolveOwnerUid(rawUid),
            updatedAt = System.currentTimeMillis()
        )
        return if (scoped.id > 0L) {
            maintenanceDao.updateEquipment(scoped)
            scoped.id
        } else {
            maintenanceDao.insertEquipment(scoped)
        }
    }

    suspend fun deleteEquipment(rawUid: String?, id: Long) {
        maintenanceDao.deleteEquipment(id, resolveOwnerUid(rawUid))
    }

    suspend fun savePlan(rawUid: String?, plan: MaintenancePlanEntity): Long {
        val uid = resolveOwnerUid(rawUid)
        val scoped = plan.copy(
            ownerUid = uid,
            notificationId = if (plan.notificationId > 0) plan.notificationId else (6100 + ((plan.title.hashCode() and 0x7FFF) % 3000)),
            updatedAt = System.currentTimeMillis()
        )
        return if (scoped.id > 0L) {
            maintenanceDao.updatePlan(scoped)
            scoped.id
        } else {
            maintenanceDao.insertPlan(scoped)
        }
    }

    suspend fun togglePlanChecklistItem(
        rawUid: String?,
        plan: MaintenancePlanEntity,
        itemIndex: Int
    ): MaintenancePlanEntity {
        val items = parseChecklist(plan.checklistSerialized).toMutableList()
        if (itemIndex in items.indices) {
            val cur = items[itemIndex]
            items[itemIndex] = cur.copy(checked = !cur.checked)
        }
        val updated = plan.copy(
            checklistSerialized = serializeChecklist(items),
            updatedAt = System.currentTimeMillis()
        )
        savePlan(rawUid, updated)
        return updated
    }

    suspend fun completePlanAndRollNextDue(
        rawUid: String?,
        plan: MaintenancePlanEntity,
        nowMillis: Long = System.currentTimeMillis()
    ): MaintenancePlanEntity {
        val resetItems = parseChecklist(plan.checklistSerialized).map { it.copy(checked = false) }
        val period = MaintenancePeriodType.entries.firstOrNull { it.name == plan.periodType }
            ?: MaintenancePeriodType.WEEKLY
        val scheduleEval = com.example.domain.maintenance.MaintenanceScheduleCalculator.computeNextDueTimestamp(
            baseMillis = nowMillis,
            periodType = period,
            customIntervalDays = plan.intervalDays.coerceAtLeast(1)
        )
        val nextDue = if (scheduleEval.isValid) {
            scheduleEval.nextDueTimestamp
        } else {
            nowMillis + TimeUnit.DAYS.toMillis(plan.intervalDays.coerceAtLeast(1).toLong())
        }
        val updated = plan.copy(
            lastCompletedTimestamp = nowMillis,
            nextDueTimestamp = nextDue,
            checklistSerialized = serializeChecklist(resetItems),
            updatedAt = nowMillis
        )
        savePlan(rawUid, updated)
        return updated
    }

    suspend fun adjustEquipmentSparePartStock(
        rawUid: String?,
        equipment: MaintenanceEquipmentEntity,
        partIndex: Int,
        delta: Int
    ): MaintenanceEquipmentEntity {
        val list = com.example.domain.maintenance.MaintenanceSparePartsCodec.parse(equipment.sparePartsCsv).toMutableList()
        if (partIndex in list.indices) {
            val cur = list[partIndex]
            list[partIndex] = cur.copy(stockQuantity = (cur.stockQuantity + delta).coerceAtLeast(0))
        }
        val updated = equipment.copy(
            sparePartsCsv = com.example.domain.maintenance.MaintenanceSparePartsCodec.serialize(list),
            updatedAt = System.currentTimeMillis()
        )
        saveEquipment(rawUid, updated)
        return updated
    }

    suspend fun deletePlan(rawUid: String?, id: Long) {
        maintenanceDao.deletePlan(id, resolveOwnerUid(rawUid))
    }

    suspend fun recordMeasurement(rawUid: String?, measurement: MaintenanceMeasurementEntity): Long {
        return maintenanceDao.insertMeasurement(
            measurement.copy(ownerUid = resolveOwnerUid(rawUid))
        )
    }

    suspend fun deleteMeasurement(rawUid: String?, id: Long) {
        maintenanceDao.deleteMeasurement(id, resolveOwnerUid(rawUid))
    }

    suspend fun saveWorkOrder(rawUid: String?, order: MaintenanceWorkOrderEntity): Long {
        val scoped = order.copy(ownerUid = resolveOwnerUid(rawUid))
        return if (scoped.id > 0L) {
            maintenanceDao.updateWorkOrder(scoped)
            scoped.id
        } else {
            maintenanceDao.insertWorkOrder(scoped)
        }
    }

    suspend fun markWorkOrderCompleted(rawUid: String?, order: MaintenanceWorkOrderEntity) {
        saveWorkOrder(
            rawUid,
            order.copy(
                status = "COMPLETED",
                completedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteWorkOrder(rawUid: String?, id: Long) {
        maintenanceDao.deleteWorkOrder(id, resolveOwnerUid(rawUid))
    }

    companion object {
        const val GUEST_OWNER_UID = "local_guest"

        fun parseChecklist(serialized: String): List<MaintenanceChecklistItem> {
            return serialized.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { line ->
                    when {
                        line.startsWith("[x] ", ignoreCase = true) ->
                            MaintenanceChecklistItem(line.substring(4).trim(), checked = true)
                        line.startsWith("[ ] ") ->
                            MaintenanceChecklistItem(line.substring(4).trim(), checked = false)
                        else -> MaintenanceChecklistItem(line, checked = false)
                    }
                }
        }

        fun serializeChecklist(items: List<MaintenanceChecklistItem>): String =
            items.joinToString("\n") { item ->
                val mark = if (item.checked) "[x]" else "[ ]"
                "$mark ${item.text.trim()}"
            }

        fun defaultChecklistForPeriod(period: MaintenancePeriodType): List<MaintenanceChecklistItem> =
            when (period) {
                MaintenancePeriodType.DAILY -> listOf(
                    MaintenanceChecklistItem("Olağandışı ses ve titreşim kontrolü", false),
                    MaintenanceChecklistItem("Yağ / gres kaçağı ve seviye gözlemi", false),
                    MaintenanceChecklistItem("Emniyet koruma kapakları ve acil stop testi", false)
                )
                MaintenancePeriodType.WEEKLY -> listOf(
                    MaintenanceChecklistItem("Filtre temizliği ve basınç farkı kontrolü", false),
                    MaintenanceChecklistItem("Kayış gerginliği ve kaplin göz muayenesi", false),
                    MaintenanceChecklistItem("Rulman yatak sıcaklığı ve RMS kontrolü", false)
                )
                MaintenancePeriodType.MONTHLY -> listOf(
                    MaintenanceChecklistItem("Planlı gresleme / yağ ikmali", false),
                    MaintenanceChecklistItem("Bağlantı cıvataları ve ankraj tork kontrolü", false),
                    MaintenanceChecklistItem("Elektrik pano bağlantı ve termal kontrol", false)
                )
                MaintenancePeriodType.ANNUAL -> listOf(
                    MaintenanceChecklistItem("Kapsamlı mekanik revizyon & rulman/keçe değişim kontrolü", false),
                    MaintenanceChecklistItem("Şanzıman / hidrolik yağ komple değişimi & numune analizi", false),
                    MaintenanceChecklistItem("Lazer kaplin hizalama ve izolasyon meger testi", false)
                )
                MaintenancePeriodType.HOURS_BASED -> listOf(
                    MaintenanceChecklistItem("Sayaç okuma ve yağlama saati doğrulama", false),
                    MaintenanceChecklistItem("Aşınma parçaları ve yedek stok kontrolü", false)
                )
            }
    }
}
