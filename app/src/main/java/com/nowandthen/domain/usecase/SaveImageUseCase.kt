package com.nowandthen.domain.usecase

import android.graphics.Bitmap
import android.net.Uri
import com.nowandthen.data.repository.ImageRepository
import javax.inject.Inject

class SaveImageUseCase @Inject constructor(
    private val repository: ImageRepository
) {
    suspend operator fun invoke(bitmap: Bitmap, displayName: String? = null): Uri? {
        return repository.saveToGallery(bitmap, displayName)
    }
}
