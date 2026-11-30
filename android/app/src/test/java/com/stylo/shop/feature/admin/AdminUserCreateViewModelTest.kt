package com.stylo.shop.feature.admin

import com.stylo.shop.MainDispatcherRule
import com.stylo.shop.core.model.UserRole
import com.stylo.shop.feature.admin.ui.users.AdminUserCreateViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AdminUserCreateViewModelTest {

    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    private fun advance() = dispatcherRule.dispatcher.scheduler.advanceUntilIdle()

    @Test
    fun `invalid fields block the request`() = runTest {
        val repository = FakeAdminUsersRepository()
        val viewModel = AdminUserCreateViewModel(repository)

        viewModel.onFullNameChange(" ")
        viewModel.onEmailChange("khong-phai-email")
        viewModel.onPasswordChange("1234567")
        viewModel.submit()
        advance()

        assertTrue(viewModel.uiState.value.nameError)
        assertTrue(viewModel.uiState.value.emailError)
        assertTrue(viewModel.uiState.value.passwordError)
        assertTrue(repository.creates.isEmpty())
    }

    @Test
    fun `valid input creates a trimmed staff account`() = runTest {
        val repository = FakeAdminUsersRepository()
        val viewModel = AdminUserCreateViewModel(repository)

        viewModel.onFullNameChange("  Nhân Viên  ")
        viewModel.onEmailChange(" nv@stylo.test ")
        viewModel.onPhoneChange(" ")
        viewModel.onPasswordChange("matkhau123")
        viewModel.submit()
        advance()

        val input = repository.creates.single()
        assertEquals("Nhân Viên", input.fullName)
        assertEquals("nv@stylo.test", input.email)
        assertNull(input.phone)
        assertEquals(UserRole.STAFF, input.role)
        assertTrue(viewModel.uiState.value.created)
    }

    @Test
    fun `choosing the admin role sends it`() = runTest {
        val repository = FakeAdminUsersRepository()
        val viewModel = AdminUserCreateViewModel(repository)

        viewModel.onFullNameChange("Quản Trị")
        viewModel.onEmailChange("qt@stylo.test")
        viewModel.onPasswordChange("matkhau123")
        viewModel.onRoleSelected(UserRole.ADMIN)
        viewModel.submit()
        advance()

        assertEquals(UserRole.ADMIN, repository.creates.single().role)
    }
}
