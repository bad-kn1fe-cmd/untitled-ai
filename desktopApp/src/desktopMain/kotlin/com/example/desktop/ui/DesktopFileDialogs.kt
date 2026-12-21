package com.example.desktop.ui

import java.io.File
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter

object DesktopFileDialogs {

    fun pickOpenFile(
        title: String,
        extensions: List<String> = emptyList(),
        description: String = "Supported files"
    ): File? {
        var result: File? = null
        val task = Runnable {
            val chooser = JFileChooser()
            chooser.dialogTitle = title
            if (extensions.isNotEmpty()) {
                chooser.fileFilter = FileNameExtensionFilter(description, *extensions.toTypedArray())
            }
            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                result = chooser.selectedFile
            }
        }
        if (SwingUtilities.isEventDispatchThread()) {
            task.run()
        } else {
            SwingUtilities.invokeAndWait(task)
        }
        return result
    }

    fun pickSaveFile(
        title: String,
        defaultName: String,
        extension: String,
        description: String = "$extension file"
    ): File? {
        var result: File? = null
        val task = Runnable {
            val chooser = JFileChooser()
            chooser.dialogTitle = title
            chooser.selectedFile = File(defaultName)
            chooser.fileFilter = FileNameExtensionFilter(description, extension)
            if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
                val f = chooser.selectedFile
                result = if (!f.name.endsWith(".$extension", ignoreCase = true)) {
                    File(f.parentFile, "${f.name}.$extension")
                } else {
                    f
                }
            }
        }
        if (SwingUtilities.isEventDispatchThread()) {
            task.run()
        } else {
            SwingUtilities.invokeAndWait(task)
        }
        return result
    }
}
