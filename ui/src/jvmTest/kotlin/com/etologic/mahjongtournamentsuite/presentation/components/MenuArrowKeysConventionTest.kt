package com.etologic.mahjongtournamentsuite.presentation.components

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Every menu walks with the arrows (12-dic-2026): a Material `DropdownMenu` takes the focus but leaves Down and Up to
 * the page. Menus use [MtsDropdownMenu]; the items of the menu of a field (`ExposedDropdownMenu`) get `Modifier.menuArrowKeys()`.
 */
class MenuArrowKeysConventionTest {
    private fun sourceFiles(): List<File> = listOf("designsystem", "ui", "adminApp", "playerApp", "suite")
        .map { File("../$it/src") }
        .filter { it.exists() }
        .flatMap { root ->
            root.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .filterNot { file -> file.path.split(File.separatorChar).any { it.endsWith("Test") || it == "test" } }
                .toList()
        }

    @Test
    fun theTestFindsTheSources() {
        assertTrue(sourceFiles().size > 100, "The scan found ${sourceFiles().size} files in ${File(".").absolutePath}.")
    }

    @Test
    fun noSourceFileUsesTheMaterialMenuDirectly() {
        val offenders = sourceFiles().filterNot { it.name == "MtsDropdownMenu.kt" }.flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                val raw = line.trim() == "import androidx.compose.material3.DropdownMenu" || Regex("""(?<![\w.])DropdownMenu\(""").containsMatchIn(line)
                if (raw) "${file.path}:${index + 1}: ${line.trim()}" else null
            }
        }
        assertEquals(emptyList(), offenders, "Use MtsDropdownMenu, so the arrows walk through the menu.")
    }

    @Test
    fun everyMenuOfAFieldWalksWithTheArrows() {
        // On the menu of a field the modifier gets no keys, so the arrows go on its items (SelectField does).
        val offenders = sourceFiles().filter { "ExposedDropdownMenu(" in it.readText() && "menuArrowKeys()" !in it.readText() }.map { it.path }
        assertEquals(emptyList(), offenders, "Put Modifier.menuArrowKeys() on the items of every ExposedDropdownMenu.")
    }
}
