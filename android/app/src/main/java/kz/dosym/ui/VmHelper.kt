package kz.dosym.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kz.dosym.data.DosymRepository
import kz.dosym.di.ServiceLocator

/** Builds a ViewModel wired to the shared [DosymRepository] via the ServiceLocator. */
@Composable
inline fun <reified VM : ViewModel> dosymViewModel(
    crossinline create: (DosymRepository) -> VM,
): VM {
    val context = LocalContext.current
    return viewModel(
        factory = viewModelFactory {
            initializer { create(ServiceLocator.repository(context)) }
        },
    )
}
