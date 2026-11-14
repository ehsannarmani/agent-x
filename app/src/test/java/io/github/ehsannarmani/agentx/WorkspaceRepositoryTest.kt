package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.workspace.StoragePermissionManager
import io.github.ehsannarmani.agentx.data.agent.local.AgentDao
import io.github.ehsannarmani.agentx.data.agent.local.WorkspaceEntity
import io.github.ehsannarmani.agentx.data.workspace.repository.WorkspaceRepositoryImpl
import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class WorkspaceRepositoryTest {

    private val agentDao = mockk<AgentDao>(relaxed = true)
    private val storagePermissionManager = mockk<StoragePermissionManager>()
    private lateinit var repository: WorkspaceRepositoryImpl

    private val mockProjectsDir = File("build/tmp/test_projects")

    @Before
    fun setUp() {
        mockProjectsDir.mkdirs()
        every { storagePermissionManager.getDefaultProjectsDir() } returns mockProjectsDir
        every { storagePermissionManager.hasAllFilesAccess() } returns true
        coEvery { agentDao.getMostRecentWorkspace() } returns null

        repository = WorkspaceRepositoryImpl(
            agentDao = agentDao,
            storagePermissionManager = storagePermissionManager
        )
    }

    @Test
    fun ensureDefaultWorkspace_createsAndReturnsDefaultWhenNoneExists() = runBlocking {
        coEvery { agentDao.getWorkspaceById("default") } returns null

        val defaultWs = repository.ensureDefaultWorkspace()

        assertNotNull(defaultWs)
        assertEquals("default", defaultWs.id)
        assertEquals("Default Project", defaultWs.name)
        assertEquals("/root/workspaces/default", defaultWs.guestPath)
        coVerify { agentDao.insertOrUpdateWorkspace(any()) }
    }

    @Test
    fun getAllWorkspaces_returnsMappedDomainList() = runBlocking {
        val entities = listOf(
            WorkspaceEntity(
                id = "ws_1",
                name = "Project Alpha",
                hostPath = mockProjectsDir.absolutePath,
                guestPath = "/workspace",
                lastOpenedAt = 1000L
            ),
            WorkspaceEntity(
                id = "ws_2",
                name = "Project Beta",
                hostPath = mockProjectsDir.absolutePath,
                guestPath = "/workspace",
                lastOpenedAt = 2000L
            )
        )
        every { agentDao.getAllWorkspaces() } returns flowOf(entities)

        val result = repository.getAllWorkspaces().first()

        assertEquals(2, result.size)
        assertEquals("Project Alpha", result[0].name)
        assertEquals("/root/workspaces/ws_1", result[0].guestPath)
        assertEquals("Project Beta", result[1].name)
        assertEquals("/root/workspaces/ws_2", result[1].guestPath)
    }

    @Test
    fun createWorkspace_insertsEntityAndReturnsDomain() = runBlocking {
        val targetDir = File(mockProjectsDir, "custom_project")
        val created = repository.createWorkspace("Custom Project", targetDir.absolutePath)

        assertEquals(8, created.id.length)
        assertEquals("Custom Project", created.name)
        assertEquals(targetDir.absolutePath, created.hostPath)
        assertEquals("/root/workspaces/${created.id}", created.guestPath)
        coVerify { agentDao.insertOrUpdateWorkspace(match { it.name == "Custom Project" && it.hostPath == targetDir.absolutePath }) }
    }

    @Test
    fun createWorkspace_withExplicitGuestPath_preservesCustomMount() = runBlocking {
        val targetDir = File(mockProjectsDir, "custom_project_2")
        val created = repository.createWorkspace("Custom Project 2", targetDir.absolutePath, "/custom/mount")

        assertEquals("Custom Project 2", created.name)
        assertEquals(targetDir.absolutePath, created.hostPath)
        assertEquals("/custom/mount", created.guestPath)
    }

    @Test
    fun setActiveWorkspace_updatesLastOpenedTimestamp() = runBlocking {
        val entity = WorkspaceEntity(
            id = "ws_active",
            name = "Active Project",
            hostPath = mockProjectsDir.absolutePath,
            guestPath = "/workspace",
            lastOpenedAt = 1000L
        )
        coEvery { agentDao.getWorkspaceById("ws_active") } returns entity

        repository.setActiveWorkspace("ws_active")

        coVerify { agentDao.updateWorkspaceLastOpened("ws_active", any()) }
        val active = repository.getActiveWorkspace()
        assertNotNull(active)
        assertEquals("ws_active", active?.id)
    }

    @Test
    fun renameWorkspace_callsDaoUpdate() = runBlocking {
        repository.renameWorkspace("ws_1", "New Name")
        coVerify { agentDao.renameWorkspace("ws_1", "New Name") }
    }

    @Test
    fun deleteWorkspace_callsDaoDelete() = runBlocking {
        repository.deleteWorkspace("ws_1")
        coVerify { agentDao.deleteWorkspace("ws_1") }
    }
}
