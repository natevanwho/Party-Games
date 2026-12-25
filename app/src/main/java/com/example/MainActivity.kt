package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.configureAppCheck
import com.example.data.local.ImposterDatabase
import com.example.data.repository.GameRepository
import com.example.data.sync.CatalogSyncScheduler
import com.example.data.sync.GitHubCatalogClient
import com.example.ui.ImposterPartyApp
import com.example.ui.theme.ImposterPartyTheme
import com.example.ui.viewmodel.ActYourAgeViewModel
import com.example.ui.viewmodel.BlankSlateViewModel
import com.example.ui.viewmodel.EmpireViewModel
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.GroupingToolViewModel
import com.example.ui.viewmodel.HerdMentalityViewModel
import com.example.ui.viewmodel.JustOneViewModel
import com.example.ui.viewmodel.MafiaViewModel
import com.example.ui.viewmodel.OneNightWerewolfViewModel
import com.example.ui.viewmodel.PacksViewModel
import com.example.ui.viewmodel.RoomHostViewModel
import com.example.ui.viewmodel.ScorecardViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val database = ImposterDatabase.getInstance(applicationContext)
        val repository = GameRepository(database.imposterDao())
        val catalogClient = GitHubCatalogClient()

        setContent {
            ImposterPartyTheme {
                val gameViewModel: GameViewModel = viewModel(
                    factory = GameViewModel.Factory(repository)
                )
                val justOneViewModel: JustOneViewModel = viewModel(
                    factory = JustOneViewModel.Factory(repository)
                )
                val empireViewModel: EmpireViewModel = viewModel(
                    factory = EmpireViewModel.Factory()
                )
                val mafiaViewModel: MafiaViewModel = viewModel(
                    factory = MafiaViewModel.Factory(repository)
                )
                val actYourAgeViewModel: ActYourAgeViewModel = viewModel(
                    factory = ActYourAgeViewModel.Factory(repository)
                )
                val herdMentalityViewModel: HerdMentalityViewModel = viewModel(
                    factory = HerdMentalityViewModel.Factory(repository)
                )
                val blankSlateViewModel: BlankSlateViewModel = viewModel(
                    factory = BlankSlateViewModel.Factory(repository)
                )
                val oneNightWerewolfViewModel: OneNightWerewolfViewModel = viewModel(
                    factory = OneNightWerewolfViewModel.Factory(application, repository)
                )
                val scorecardViewModel: ScorecardViewModel = viewModel(
                    factory = ScorecardViewModel.Factory(application, repository)
                )
                val groupingToolViewModel: GroupingToolViewModel = viewModel(
                    factory = GroupingToolViewModel.Factory(application)
                )
                val packsViewModel: PacksViewModel = viewModel(
                    factory = PacksViewModel.Factory(repository, catalogClient)
                )
                val roomHostViewModel: RoomHostViewModel = viewModel(
                    factory = RoomHostViewModel.Factory(repository)
                )

                val syncPrefs by packsViewModel.syncPreferences.collectAsStateWithLifecycle()

                LaunchedEffect(syncPrefs.autoTopUpEnabled) {
                    CatalogSyncScheduler.syncSchedule(applicationContext, syncPrefs.autoTopUpEnabled)
                }

                LaunchedEffect(Unit) {
                    val isConnected = CatalogSyncScheduler.isNetworkConnected(applicationContext)
                    packsViewModel.maybeRunStartupCatalogSync(isConnected)
                }

                ImposterPartyApp(
                    gameViewModel = gameViewModel,
                    justOneViewModel = justOneViewModel,
                    empireViewModel = empireViewModel,
                    mafiaViewModel = mafiaViewModel,
                    actYourAgeViewModel = actYourAgeViewModel,
                    herdMentalityViewModel = herdMentalityViewModel,
                    blankSlateViewModel = blankSlateViewModel,
                    oneNightWerewolfViewModel = oneNightWerewolfViewModel,
                    scorecardViewModel = scorecardViewModel,
                    groupingToolViewModel = groupingToolViewModel,
                    packsViewModel = packsViewModel,
                    roomHostViewModel = roomHostViewModel
                )
            }
        }
    }
}
