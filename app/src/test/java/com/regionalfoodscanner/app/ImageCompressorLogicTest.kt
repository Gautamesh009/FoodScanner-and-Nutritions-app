package com.regionalfoodscanner.app

import com.regionalfoodscanner.app.data.camera.ImageCompressor
import org.junit.Assert.assertEquals
import org.junit.Test

class ImageCompressorLogicTest {

    @Test
    fun calculateTargetDimensions_downscalesWidePhotoTo1024Width() {
        // Arrange
        val sourceWidth = 4096
        val sourceHeight = 3072

        // Act
        val result = ImageCompressor.calculateTargetDimensions(sourceWidth, sourceHeight)

        // Assert
        assertEquals(1024, result.width)
        assertEquals(768, result.height)
    }

    @Test
    fun calculateTargetDimensions_keepsSmallerImageUnchanged() {
        // Arrange
        val sourceWidth = 800
        val sourceHeight = 600

        // Act
        val result = ImageCompressor.calculateTargetDimensions(sourceWidth, sourceHeight)

        // Assert
        assertEquals(800, result.width)
        assertEquals(600, result.height)
    }
}
