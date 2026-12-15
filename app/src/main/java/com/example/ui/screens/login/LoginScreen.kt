package com.example.ui.screens.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.i18n.AppStrings
import com.example.ui.components.HridoyBrandEmblem
import com.example.ui.components.HridoyTextField
import com.example.ui.components.LanguageToggleChip
import com.example.ui.theme.DeepGreen
import com.example.ui.theme.DeepGreenDark
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.OnDueRedContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onCustomerLoginSuccess: () -> Unit,
    onAdminLoginSuccess: (mustChangePassword: Boolean) -> Unit,
    onNavigateToRegister: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val language by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val strings = AppStrings.forLanguage(language)
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Pinned status bar background so scrolled content never overlaps system icons
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepGreenDark)
                .windowInsetsTopHeight(WindowInsets.statusBars)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Deep Green atmospheric hero header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(DeepGreenDark, DeepGreen, Color(0xFF0E664E))
                        )
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_brand_banner),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.28f)
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PureWhite.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = strings.dhakaTimezoneBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.9f),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        LanguageToggleChip(
                            currentLanguage = language,
                            onToggleLanguage = viewModel::setLanguage,
                            onDarkSurface = true
                        )
                    }
                    HridoyBrandEmblem(
                        strings = strings,
                        lightOnDark = true,
                        modifier = Modifier.padding(bottom = 22.dp)
                    )
                }
            }

                // Overlapping Login Card (no admin selector / no admin instructions)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .offset(y = (-28).dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        Text(
                            text = strings.welcomeBack,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.loginSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        HridoyTextField(
                            value = uiState.identifier,
                            onValueChange = viewModel::onIdentifierChanged,
                            label = strings.usernameOrMobileLabel,
                            placeholder = strings.usernameOrMobileHint,
                            leadingIcon = Icons.Rounded.Person,
                            testTag = "login_identifier_input",
                            errorText = when (uiState.identifierError) {
                                LoginErrorKey.IDENTIFIER_REQUIRED -> strings.errorIdentifierRequired
                                else -> null
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            )
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        HridoyTextField(
                            value = uiState.password,
                            onValueChange = viewModel::onPasswordChanged,
                            label = strings.passwordLabel,
                            placeholder = strings.passwordHint,
                            leadingIcon = Icons.Rounded.Lock,
                            testTag = "login_password_input",
                            errorText = when (uiState.passwordError) {
                                LoginErrorKey.PASSWORD_REQUIRED -> strings.errorPasswordRequired
                                else -> null
                            },
                            visualTransformation = if (uiState.isPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    viewModel.submitLogin(onCustomerLoginSuccess, onAdminLoginSuccess)
                                }
                            ),
                            trailingIcon = {
                                IconButton(
                                    onClick = viewModel::togglePasswordVisibility,
                                    modifier = Modifier.testTag("login_password_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isPasswordVisible) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = if (uiState.isPasswordVisible) {
                                            strings.hidePassword
                                        } else {
                                            strings.showPassword
                                        },
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = viewModel::openResetSheet,
                                modifier = Modifier.testTag("forgot_password_button")
                            ) {
                                Text(
                                    text = strings.forgotPassword,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldGreenDark
                                )
                            }
                        }

                        AnimatedVisibility(visible = uiState.generalError != LoginErrorKey.NONE) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DueRedContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = DueRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    val errorMessage = when (uiState.generalError) {
                                        LoginErrorKey.RATE_LIMITED -> String.format(
                                            strings.errorRateLimited,
                                            uiState.retryAfterSeconds
                                        )
                                        LoginErrorKey.ACCOUNT_BLOCKED -> strings.errorAccountBlocked
                                        LoginErrorKey.INVALID_CREDENTIALS -> strings.errorInvalidCredentials
                                        else -> ""
                                    }
                                    Text(
                                        text = errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnDueRedContainer
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                viewModel.submitLogin(onCustomerLoginSuccess, onAdminLoginSuccess)
                            },
                            enabled = !uiState.isLoading,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepGreen,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("login_submit_button")
                        ) {
                            if (uiState.isLoading) {
                                CircularProgressIndicator(
                                    color = PureWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(strings.signingIn, style = MaterialTheme.typography.labelLarge)
                            } else {
                                Text(strings.signInButton, style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            Text(
                                text = strings.newToShop,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedButton(
                            onClick = onNavigateToRegister,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.25.dp, EmeraldGreenDark),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("create_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.createCustomerAccount,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Clean Security Footer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = EmeraldGreenDark,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = strings.encryptedSessionNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

    if (uiState.showResetSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissResetSheet,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = strings.resetPasswordTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.resetPasswordSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))

                if (uiState.resetSuccessMessage) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = OnEmeraldContainer
                            )
                            Text(
                                text = strings.passwordResetSuccess,
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnEmeraldContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = viewModel::dismissResetSheet,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text(strings.close)
                    }
                } else {
                    HridoyTextField(
                        value = uiState.resetMobile,
                        onValueChange = viewModel::onResetMobileChanged,
                        label = strings.registeredMobileLabel,
                        placeholder = strings.mobileNumberHint,
                        leadingIcon = Icons.Rounded.PhoneAndroid,
                        testTag = "reset_mobile_input",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HridoyTextField(
                        value = uiState.resetNewPassword,
                        onValueChange = viewModel::onResetNewPasswordChanged,
                        label = strings.newPasswordLabel,
                        placeholder = strings.passwordHint,
                        leadingIcon = Icons.Rounded.Lock,
                        testTag = "reset_new_password_input",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HridoyTextField(
                        value = uiState.resetConfirmPassword,
                        onValueChange = viewModel::onResetConfirmPasswordChanged,
                        label = strings.confirmNewPasswordLabel,
                        placeholder = strings.passwordHint,
                        leadingIcon = Icons.Rounded.Lock,
                        testTag = "reset_confirm_password_input",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        )
                    )

                    if (uiState.resetError != ResetErrorKey.NONE) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val resetErr = when (uiState.resetError) {
                            ResetErrorKey.MOBILE_INVALID -> strings.errorMobileInvalid
                            ResetErrorKey.PASSWORD_TOO_SHORT -> strings.errorPasswordTooShort
                            ResetErrorKey.PASSWORD_MISMATCH -> strings.errorPasswordMismatch
                            ResetErrorKey.ACCOUNT_NOT_FOUND -> strings.errorAccountNotFound
                            ResetErrorKey.NONE -> ""
                        }
                        Text(
                            text = resetErr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = viewModel::dismissResetSheet,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Text(strings.cancel)
                        }
                        Button(
                            onClick = viewModel::submitPasswordReset,
                            enabled = !uiState.isResetLoading,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(50.dp)
                                .testTag("reset_password_submit")
                        ) {
                            if (uiState.isResetLoading) {
                                CircularProgressIndicator(
                                    color = PureWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(strings.updatePasswordButton)
                            }
                        }
                    }
                }
            }
        }
    }
}
