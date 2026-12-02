package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpressDao {

    // --- Resellers ---
    @Query("SELECT * FROM resellers WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getResellerByEmail(email: String): ResellerEntity?

    @Query("SELECT * FROM resellers WHERE id = :id LIMIT 1")
    fun observeReseller(id: Long): Flow<ResellerEntity?>

    @Query("SELECT * FROM resellers WHERE id = :id LIMIT 1")
    suspend fun getResellerById(id: Long): ResellerEntity?

    @Query("SELECT * FROM resellers ORDER BY id ASC LIMIT 1")
    suspend fun getPrimaryReseller(): ResellerEntity?

    @Query("SELECT * FROM resellers ORDER BY id ASC LIMIT 1")
    fun observePrimaryReseller(): Flow<ResellerEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReseller(reseller: ResellerEntity): Long

    @Update
    suspend fun updateReseller(reseller: ResellerEntity)

    // --- Client Devices (Isolated per resellerId) ---
    @Query("SELECT * FROM client_devices WHERE resellerId = :resellerId ORDER BY createdAtMillis DESC")
    fun observeClientsForReseller(resellerId: Long): Flow<List<ClientDeviceEntity>>

    @Query("SELECT * FROM client_devices WHERE UPPER(activationCode) = UPPER(:activationCode) LIMIT 1")
    fun observeDeviceByActivationCode(activationCode: String): Flow<ClientDeviceEntity?>

    @Query("SELECT * FROM client_devices WHERE UPPER(activationCode) = UPPER(:activationCode) LIMIT 1")
    suspend fun getDeviceByActivationCode(activationCode: String): ClientDeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClientDevice(device: ClientDeviceEntity): Long

    @Query("DELETE FROM client_devices WHERE id = :deviceId AND resellerId = :resellerId")
    suspend fun deleteClientDevice(deviceId: Long, resellerId: Long)

    @Query("UPDATE client_devices SET lastSeenAtMillis = :seenAtMillis WHERE UPPER(activationCode) = UPPER(:activationCode)")
    suspend fun updateDeviceHeartbeat(activationCode: String, seenAtMillis: Long)

    // --- Backgrounds ---
    @Query("SELECT * FROM backgrounds WHERE resellerId = :resellerId ORDER BY id ASC")
    fun observeBackgrounds(resellerId: Long): Flow<List<BackgroundItemEntity>>

    @Query("SELECT * FROM backgrounds WHERE resellerId = :resellerId AND isSelected = 1 LIMIT 1")
    fun observeSelectedBackground(resellerId: Long): Flow<BackgroundItemEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackground(item: BackgroundItemEntity): Long

    @Query("UPDATE backgrounds SET isSelected = CASE WHEN id = :selectedId THEN 1 ELSE 0 END WHERE resellerId = :resellerId")
    suspend fun selectBackground(resellerId: Long, selectedId: Long)

    @Query("DELETE FROM backgrounds WHERE id = :id AND resellerId = :resellerId AND sourceType != 'PRESET'")
    suspend fun deleteCustomBackground(id: Long, resellerId: Long)

    // --- Ad Media ---
    @Query("SELECT * FROM ad_media WHERE resellerId = :resellerId ORDER BY displayOrder ASC, id DESC")
    fun observeAdMedia(resellerId: Long): Flow<List<AdMediaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdMedia(ad: AdMediaEntity): Long

    @Query("UPDATE ad_media SET isActive = :active WHERE id = :id AND resellerId = :resellerId")
    suspend fun setAdMediaActive(id: Long, resellerId: Long, active: Boolean)

    @Query("DELETE FROM ad_media WHERE id = :id AND resellerId = :resellerId")
    suspend fun deleteAdMedia(id: Long, resellerId: Long)

    // --- Layouts & App Grid Slots ---
    @Query("SELECT * FROM layout_slots WHERE resellerId = :resellerId ORDER BY layoutNumber ASC, slotIndex ASC")
    fun observeAllLayoutSlots(resellerId: Long): Flow<List<LayoutSlotEntity>>

    @Query("SELECT * FROM layout_slots WHERE resellerId = :resellerId AND layoutNumber = :layoutNumber ORDER BY slotIndex ASC")
    fun observeLayoutSlots(resellerId: Long, layoutNumber: Int): Flow<List<LayoutSlotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLayoutSlots(slots: List<LayoutSlotEntity>)

    // --- Notifications ---
    @Query(
        """
        SELECT * FROM launcher_notifications
        WHERE resellerId = :resellerId
          AND (targetActivationCode = '*' OR UPPER(targetActivationCode) = UPPER(:activationCode))
        ORDER BY createdAtMillis DESC
        """
    )
    fun observeNotificationsForDevice(resellerId: Long, activationCode: String): Flow<List<LauncherNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: LauncherNotificationEntity): Long

    @Query("UPDATE launcher_notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: Long)

    @Query(
        """
        UPDATE launcher_notifications SET isRead = 1
        WHERE resellerId = :resellerId
          AND (targetActivationCode = '*' OR UPPER(targetActivationCode) = UPPER(:activationCode))
        """
    )
    suspend fun markAllNotificationsRead(resellerId: Long, activationCode: String)

    // --- User Favorites ---
    @Query("SELECT * FROM favorite_apps ORDER BY addedAtMillis DESC")
    fun observeFavorites(): Flow<List<FavoriteAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(fav: FavoriteAppEntity)

    @Query("DELETE FROM favorite_apps WHERE packageName = :packageName")
    suspend fun deleteFavorite(packageName: String)

    // --- Layout 4 User Custom Slots ---
    @Query("SELECT * FROM user_custom_slots ORDER BY slotIndex ASC")
    fun observeUserCustomSlots(): Flow<List<UserCustomSlotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserCustomSlot(slot: UserCustomSlotEntity)

    @Query("DELETE FROM user_custom_slots WHERE slotIndex = :slotIndex")
    suspend fun clearUserCustomSlot(slotIndex: Int)
}
