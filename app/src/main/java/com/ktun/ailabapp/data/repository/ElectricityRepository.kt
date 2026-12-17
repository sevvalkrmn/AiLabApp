package com.ktun.ailabapp.data.repository

import com.ktun.ailabapp.util.toUserMessage
import com.ktun.ailabapp.data.remote.api.ElectricityApi
import com.ktun.ailabapp.data.remote.dto.request.ElectricityControlRequest
import com.ktun.ailabapp.data.remote.dto.response.ElectricityControlResponse
import com.ktun.ailabapp.domain.repository.IElectricityRepository
import com.ktun.ailabapp.util.NetworkResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ElectricityRepository @Inject constructor(
    private val electricityApi: ElectricityApi
) : IElectricityRepository {
    override suspend fun controlDevice(deviceId: String, turnOn: Boolean): NetworkResult<ElectricityControlResponse> =
        withContext(Dispatchers.IO) {
            try {
                val request = ElectricityControlRequest(deviceId = deviceId, turnOn = turnOn)
                val response = electricityApi.controlDevice(request)

                if (response.isSuccessful) {
                    val body = response.body()
                    when {
                        body == null -> NetworkResult.Error("Yanıt boş döndü")
                        // Sözleşme: bilinmeyen deviceId 200 OK ile success=false döner
                        !body.success -> NetworkResult.Error(
                            body.message.takeIf { it.isNotBlank() } ?: "Cihaz bulunamadı veya işlem uygulanamadı"
                        )
                        else -> NetworkResult.Success(body)
                    }
                } else {
                    NetworkResult.Error(
                        when (response.code()) {
                            // Sunucuda elektrik kontrolü yalnızca Admin'e açık
                            403 -> "Bu işlem için yönetici (Admin) yetkisi gerekiyor."
                            401 -> "Oturum süresi doldu. Lütfen tekrar giriş yapın."
                            else -> "İşlem başarısız: ${response.code()}"
                        }
                    )
                }
            } catch (e: Exception) {
                NetworkResult.Error(e.toUserMessage())
            }
        }
}
