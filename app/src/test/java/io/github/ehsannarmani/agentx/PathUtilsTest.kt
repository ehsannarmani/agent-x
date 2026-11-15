package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.utils.PathUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class PathUtilsTest {

    @Test
    fun formatDisplayPath_stripsAndroidStoragePrefixes() {
        assertEquals("/Downloads/Project", PathUtils.formatDisplayPath("/storage/emulated/0/Downloads/Project"))
        assertEquals("/Downloads", PathUtils.formatDisplayPath("/storage/emulated/0/Downloads"))
        assertEquals("/Download/App", PathUtils.formatDisplayPath("/storage/0/Download/App"))
        assertEquals("/Documents", PathUtils.formatDisplayPath("/sdcard/Documents"))
        assertEquals("/Projects", PathUtils.formatDisplayPath("/storage/ABCD-1234/Projects"))
        assertEquals("/", PathUtils.formatDisplayPath("/storage/emulated/0"))
        assertEquals("/", PathUtils.formatDisplayPath("/storage/emulated/0/"))
    }

    @Test
    fun formatDisplayPath_handlesCustomPathsAndEmpty() {
        assertEquals("", PathUtils.formatDisplayPath(null))
        assertEquals("", PathUtils.formatDisplayPath(""))
        assertEquals("/workspace", PathUtils.formatDisplayPath("/workspace"))
        assertEquals("/Downloads", PathUtils.formatDisplayPath("Downloads"))
    }

    @Test
    fun formatUserDisplayDirectory_resolvesHostAndSubpaths() {
        assertEquals(
            "/Downloads/Agent",
            PathUtils.formatUserDisplayDirectory(
                hostWorkspacePath = "/storage/emulated/0/Downloads/Agent",
                workingDirectory = "/workspace"
            )
        )

        assertEquals(
            "/Downloads/Agent/src",
            PathUtils.formatUserDisplayDirectory(
                hostWorkspacePath = "/storage/emulated/0/Downloads/Agent",
                workingDirectory = "/workspace/src"
            )
        )

        assertEquals(
            "/Downloads/Agent/app/build",
            PathUtils.formatUserDisplayDirectory(
                hostWorkspacePath = "/storage/emulated/0/Downloads/Agent",
                workingDirectory = "/root/workspaces/ws1/app/build",
                guestWorkspacePath = "/root/workspaces/ws1"
            )
        )
    }
}
