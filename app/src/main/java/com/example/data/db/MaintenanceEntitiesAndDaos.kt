package com.example.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "maintenance_equipment",
    indices = [Index(value = ["ownerUid"])]
)
data class MaintenanceEquipmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ownerUid: String,
    val assetCode: String,
    val name: String,
    val location: String,
    val modelSerial: String,
    val operatingHours: Double = 0.0,
    val lubricantSpec: String = "ISO VG 46 / NLGI 2",
    val greaseIntervalHours: Double = 500.0,
    val lastServiceHours: Double = 0.0,
    val sparePartsCsv: String = "",
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "maintenance_plans",
    indices = [Index(value = ["ownerUid"])]
)
data class MaintenancePlanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ownerUid: String,
    val equipmentId: Long = 0L,
    val equipmentName: String,
    val title: String,
    val periodType: String, // DAILY, WEEKLY, MONTHLY, ANNUAL, HOURS_BASED
    val intervalDays: Int,
    val nextDueTimestamp: Long,
    val lastCompletedTimestamp: Long? = null,
    val checklistSerialized: String = "", // lines formatted as "[ ] item" or "[x] item"
    val reminderEnabled: Boolean = true,
    val notificationId: Int = 6000,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "maintenance_measurements",
    indices = [Index(value = ["ownerUid"])]
)
data class MaintenanceMeasurementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ownerUid: String,
    val equipmentId: Long = 0L,
    val equipmentName: String,
    val measurementType: String, // VIBRATION_RMS, TEMPERATURE, OIL_ANALYSIS, OEE_SHIFT
    val primaryValue: Double,
    val secondaryValue: Double? = null,
    val tertiaryValue: Double? = null,
    val unit: String,
    val zoneOrStatus: String,
    val notes: String = "",
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "maintenance_work_orders",
    indices = [Index(value = ["ownerUid"])]
)
data class MaintenanceWorkOrderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ownerUid: String,
    val equipmentId: Long = 0L,
    val equipmentName: String,
    val reportType: String, // FAILURE_REPORT, PREVENTIVE_ORDER, PREDICTIVE_ORDER
    val title: String,
    val description: String,
    val downtimeHours: Double = 0.0,
    val priority: String = "MEDIUM", // LOW, MEDIUM, HIGH, CRITICAL
    val status: String = "OPEN", // OPEN, IN_PROGRESS, COMPLETED
    val assignedTo: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Dao
interface MaintenanceDao {
    // Equipment
    @Query("SELECT * FROM maintenance_equipment WHERE ownerUid = :ownerUid ORDER BY updatedAt DESC")
    fun observeEquipment(ownerUid: String): Flow<List<MaintenanceEquipmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEquipment(item: MaintenanceEquipmentEntity): Long

    @Update
    suspend fun updateEquipment(item: MaintenanceEquipmentEntity)

    @Query("DELETE FROM maintenance_equipment WHERE id = :id AND ownerUid = :ownerUid")
    suspend fun deleteEquipment(id: Long, ownerUid: String)

    // Plans & Checklists
    @Query("SELECT * FROM maintenance_plans WHERE ownerUid = :ownerUid ORDER BY nextDueTimestamp ASC")
    fun observePlans(ownerUid: String): Flow<List<MaintenancePlanEntity>>

    @Query("SELECT * FROM maintenance_plans WHERE ownerUid = :ownerUid ORDER BY nextDueTimestamp ASC")
    suspend fun getPlansSnapshot(ownerUid: String): List<MaintenancePlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: MaintenancePlanEntity): Long

    @Update
    suspend fun updatePlan(plan: MaintenancePlanEntity)

    @Query("DELETE FROM maintenance_plans WHERE id = :id AND ownerUid = :ownerUid")
    suspend fun deletePlan(id: Long, ownerUid: String)

    // Measurements & Predictive Trends
    @Query("SELECT * FROM maintenance_measurements WHERE ownerUid = :ownerUid ORDER BY recordedAt DESC")
    fun observeMeasurements(ownerUid: String): Flow<List<MaintenanceMeasurementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(measurement: MaintenanceMeasurementEntity): Long

    @Query("DELETE FROM maintenance_measurements WHERE id = :id AND ownerUid = :ownerUid")
    suspend fun deleteMeasurement(id: Long, ownerUid: String)

    // Work Orders & Failure Reports
    @Query("SELECT * FROM maintenance_work_orders WHERE ownerUid = :ownerUid ORDER BY createdAt DESC")
    fun observeWorkOrders(ownerUid: String): Flow<List<MaintenanceWorkOrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkOrder(order: MaintenanceWorkOrderEntity): Long

    @Update
    suspend fun updateWorkOrder(order: MaintenanceWorkOrderEntity)

    @Query("DELETE FROM maintenance_work_orders WHERE id = :id AND ownerUid = :ownerUid")
    suspend fun deleteWorkOrder(id: Long, ownerUid: String)
}
