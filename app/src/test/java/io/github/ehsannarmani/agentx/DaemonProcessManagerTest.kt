package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.linux.daemon.DefaultDaemonProcessManager
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream

class DaemonProcessManagerTest {

    private lateinit var daemonManager: DefaultDaemonProcessManager

    @Before
    fun setUp() {
        daemonManager = DefaultDaemonProcessManager()
    }

    @Test
    fun registerProcess_storesActiveDaemonAndReturnsInfo() {
        val mockProcess = mockk<Process>(relaxed = true)
        every { mockProcess.isAlive } returns true
        every { mockProcess.inputStream } returns ByteArrayInputStream("server ready\n".toByteArray())
        every { mockProcess.errorStream } returns ByteArrayInputStream("".toByteArray())

        val info = daemonManager.registerProcess(
            command = "npm run dev",
            workingDirectory = "/workspace/my-app",
            process = mockProcess,
            initialStdout = "initial ready\n"
        )

        assertNotNull(info.id)
        assertEquals("npm run dev", info.command)
        assertEquals("/workspace/my-app", info.workingDirectory)
        assertTrue(info.isAlive)

        val active = daemonManager.getActiveProcesses()
        assertEquals(1, active.size)
        assertEquals(info.id, active[0].id)
    }

    @Test
    fun stopProcess_terminatesProcessAndRemovesFromActive() {
        val mockProcess = mockk<Process>(relaxed = true)
        every { mockProcess.isAlive } returns true
        every { mockProcess.inputStream } returns ByteArrayInputStream("".toByteArray())
        every { mockProcess.errorStream } returns ByteArrayInputStream("".toByteArray())

        val info = daemonManager.registerProcess(
            command = "python -m http.server 8080",
            workingDirectory = "/workspace",
            process = mockProcess
        )

        val stopped = daemonManager.stopProcess(info.id)
        assertTrue(stopped)
        verify { mockProcess.destroy() }

        val active = daemonManager.getActiveProcesses()
        assertTrue(active.isEmpty())
    }

    @Test
    fun stopProcessesForDirectory_stopsMatchingDaemonsOnly() {
        val mockProcess1 = mockk<Process>(relaxed = true)
        every { mockProcess1.isAlive } returns true
        every { mockProcess1.inputStream } returns ByteArrayInputStream("".toByteArray())
        every { mockProcess1.errorStream } returns ByteArrayInputStream("".toByteArray())

        val mockProcess2 = mockk<Process>(relaxed = true)
        every { mockProcess2.isAlive } returns true
        every { mockProcess2.inputStream } returns ByteArrayInputStream("".toByteArray())
        every { mockProcess2.errorStream } returns ByteArrayInputStream("".toByteArray())

        daemonManager.registerProcess("vite", "/workspace/app1", mockProcess1)
        daemonManager.registerProcess("vite", "/workspace/app2", mockProcess2)

        val stopped = daemonManager.stopProcessesForDirectory("/workspace/app1")
        assertEquals(1, stopped)

        val active = daemonManager.getActiveProcesses()
        assertEquals(1, active.size)
        assertEquals("/workspace/app2", active[0].workingDirectory)
    }
}
