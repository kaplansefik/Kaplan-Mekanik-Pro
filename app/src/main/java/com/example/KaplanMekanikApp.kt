package com.example

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.membership.AiUsageLog
import com.example.data.membership.attemptAutoSignIn
import com.example.ui.components.KaplanNavigationDrawerSheet
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.KaplanBottomNavigationBar
import com.example.ui.screens.KaplanNavigationRail
import com.example.data.db.AppDatabase
import com.example.data.db.BearingCatalogEntity
import com.example.data.db.CalculationEntity
import com.example.data.db.SealDatabase
import com.example.data.repository.AiConversationRepository
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.SealCatalogRepository
import com.example.ui.screens.PulleyBeltScreen
import com.example.ui.screens.SealCatalogScreen
import com.example.domain.drawing.GearDrawingParams
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AccumulatorScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.BearingCatalogScreen
import com.example.ui.screens.BearingScreen
import com.example.ui.screens.CatalogSearchMode
import com.example.ui.screens.CylinderScreen
import com.example.ui.screens.DiagramsScreen
import com.example.ui.screens.GdtScreen
import com.example.ui.screens.GearDrawingScreen
import com.example.ui.screens.GearScreen
import com.example.ui.screens.HeatScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MaterialLibraryScreen
import com.example.ui.screens.MechanicsScreen
import com.example.ui.screens.MotorScreen
import com.example.ui.screens.PipeScreen
import com.example.ui.screens.PumpScreen
import com.example.ui.screens.ReducerScreen
import com.example.ui.screens.ToleranceScreen
import com.example.ui.screens.UnitConverterScreen
import com.example.ui.theme.KaplanDashboardAccentPrimary
import com.example.ui.theme.KaplanDashboardBg
import com.example.ui.theme.KaplanDashboardCard

import com.example.data.repository.KeywayStandardRepository
import com.example.data.repository.MaintenanceRepository
import com.example.data.repository.NoteRepository
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.PlatformModuleRegistry
import com.example.domain.visualization3d.Reducer3DParams
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.DisciplineHubScreen
import com.example.ui.screens.Gear3DScreen
import com.example.ui.screens.MembershipScreen
import com.example.ui.screens.MembershipViewModel
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.Reducer3DScreen
import com.example.ui.screens.automation.AutomationToolScreen
import com.example.ui.screens.civil.CivilToolScreen
import com.example.ui.screens.electrical.ElectricalToolScreen
import com.example.ui.screens.fluid.ValveAndPneumaticAirScreen
import com.example.ui.screens.maintenance.MaintenanceToolScreen
import com.example.ui.screens.manufacturing.ManufacturingToolScreen
import com.example.ui.screens.shared.PdfReportPreviewScreen
import com.example.ui.screens.shared.SharedReportPackScreen
import com.example.ui.screens.shared.SharedTechnicalCalcsScreen
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

enum class AppScreen {
    HOME,
    DISCIPLINE_HUB,
    TOLERANCE,
    GDT,
    MECHANICS,
    MATERIALS,
    DIAGRAMS,
    UNIT_CONVERTER,
    CYLINDER,
    PUMP,
    ACCUMULATOR,
    PIPE,
    HYD_VALVE_PNEUMATIC,
    MOTOR,
    HEAT,
    ASSISTANT,
    HISTORY,
    ABOUT,
    GEAR,
    GEAR_DRAWING,
    GEAR_3D,
    REDUCER,
    REDUCER_3D,
    BEARING,
    BEARING_CATALOG,
    SEAL_CATALOG,
    PULLEY_BELT,
    NOTES,
    MEMBERSHIP,
    ADMIN_PANEL,
    ELECTRICAL_TOOL,
    AUTOMATION_TOOL,
    MANUFACTURING_TOOL,
    MAINTENANCE_TOOL,
    CIVIL_TOOL,
    SHARED_TECHNICAL_CALCS,
    SHARED_REPORT_PACK,
    PDF_REPORT_PREVIEW
}

@Composable
fun KaplanMekanikApp(
    requireSignInOnLaunch: Boolean = false,
    initialIsSignedInOverride: Boolean? = null,
    initialBackgroundLoading: Boolean = false
) {
    val context = LocalContext.current
    val database = remember { AppDatabase.getDatabase(context) }
    val sealDatabase = remember { SealDatabase.getDatabase(context) }
    val repository = remember { CalculationRepository(database.calculationDao()) }
    val catalogRepository = remember { BearingCatalogRepository(database.bearingCatalogDao()) }
    val sealRepository = remember { SealCatalogRepository(sealDatabase.sealCatalogDao()) }
    val keywayRepository = remember { KeywayStandardRepository(database.keywayStandardDao()) }
    val noteRepository = remember { NoteRepository(database.noteDao()) }
    val maintenanceRepository = remember { MaintenanceRepository(database.maintenanceDao()) }
    val aiConversationRepository = remember { AiConversationRepository(database.aiChatDao()) }
    val favoriteRepository = remember {
        FavoriteRepository(
            favoriteDao = database.favoriteDao(),
            calculationDao = database.calculationDao(),
            sealCatalogDao = sealDatabase.sealCatalogDao()
        )
    }
    var activeGearDrawingParams by remember { mutableStateOf<GearDrawingParams?>(null) }
    var activeGear3DParams by remember { mutableStateOf<GearDrawingParams?>(null) }
    var activeReducer3DParams by remember { mutableStateOf<Reducer3DParams?>(null) }
    var activeCatalogBearing by remember { mutableStateOf<BearingCatalogEntity?>(null) }
    var catalogInitialMode by remember { mutableStateOf(CatalogSearchMode.DIMENSION) }
    var activeDetailBearingCode by remember { mutableStateOf<String?>(null) }
    var activeDetailBearingManufacturer by remember { mutableStateOf<String?>(null) }
    var activeDetailSealCode by remember { mutableStateOf<String?>(null) }
    var activeDetailSealManufacturer by remember { mutableStateOf<String?>(null) }
    var mechanicsInitialTab by remember { mutableStateOf(0) }
    var docTransferBearingD by remember { mutableStateOf<Double?>(null) }
    var docTransferBearingOuterD by remember { mutableStateOf<Double?>(null) }
    var docTransferBearingWidth by remember { mutableStateOf<Double?>(null) }
    var docTransferShaftD by remember { mutableStateOf<Double?>(null) }
    var assistantInitialTab by remember { mutableStateOf(0) }
    var assistantPrefillQuestion by remember { mutableStateOf<String?>(null) }
    var activeDiscipline by remember { mutableStateOf(EngineeringDiscipline.MECHANICAL) }
    var activeElectricalToolKey by remember { mutableStateOf("elec_fundamentals") }
    var activeAutomationToolKey by remember { mutableStateOf("auto_plc_io") }
    var activeManufacturingToolKey by remember { mutableStateOf("mfg_machining_cutting") }
    var activeMaintenanceToolKey by remember { mutableStateOf("maint_oee_mtbf") }
    var activeCivilToolKey by remember { mutableStateOf("civil_beam_column_statics") }
    var heatInitialTab by remember { mutableIntStateOf(0) }
    var materialsInitialTab by remember { mutableIntStateOf(0) }
    var activePdfPreviewRecord by remember { mutableStateOf<CalculationEntity?>(null) }
    var activePdfBundleTitle by remember { mutableStateOf("Mühendislik Raporu") }

    val membershipViewModel: MembershipViewModel = viewModel(
        factory = MembershipViewModel.Factory(context)
    )
    val membershipState by membershipViewModel.uiState.collectAsStateWithLifecycle()
    val maintenancePlans by remember(maintenanceRepository, membershipState.currentUid) {
        maintenanceRepository.observePlans(membershipState.currentUid)
    }.collectAsState(initial = emptyList())
    val dueMaintenanceReminders = remember(maintenancePlans) {
        val threshold = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(3)
        maintenancePlans.filter { it.reminderEnabled && it.nextDueTimestamp <= threshold }
    }

    val isEffectiveSignedIn = initialIsSignedInOverride ?: membershipState.isSignedIn
    var isStartupWarmingUp by remember { mutableStateOf(initialBackgroundLoading) }

    LaunchedEffect(Unit) {
        if (initialIsSignedInOverride == null) {
            isStartupWarmingUp = true
            withContext(Dispatchers.IO) {
                database.openHelper.readableDatabase
                sealDatabase.openHelper.readableDatabase
            }
            val credentialManager = CredentialManager.create(context)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { isStartupWarmingUp = false },
                onUnauthenticated = { isStartupWarmingUp = false },
                scope = this
            )
        }
    }

    DisposableEffect(repository, membershipViewModel) {
        repository.onCalculationSavedListener = {
            membershipViewModel.recordCalculationIfSignedIn()
        }
        onDispose {
            repository.onCalculationSavedListener = null
        }
    }

    // Screen backstack & preserved Home tab state
    var homeSelectedTab by remember { mutableIntStateOf(0) }
    val initialScreen = remember(requireSignInOnLaunch, isEffectiveSignedIn) {
        if (requireSignInOnLaunch && !isEffectiveSignedIn) AppScreen.MEMBERSHIP else AppScreen.HOME
    }
    var redirectHomeAfterSignIn by remember {
        mutableStateOf(requireSignInOnLaunch && !isEffectiveSignedIn)
    }
    val screenStack = remember { mutableStateListOf(initialScreen) }
    val currentScreen = screenStack.lastOrNull() ?: AppScreen.HOME

    fun navigateTo(screen: AppScreen) {
        if (screen == AppScreen.MEMBERSHIP && !isEffectiveSignedIn) {
            redirectHomeAfterSignIn = true
        }
        if (screenStack.lastOrNull() != screen) {
            screenStack.add(screen)
        }
    }

    fun navigateBack() {
        if (screenStack.size > 1) {
            screenStack.removeAt(screenStack.lastIndex)
        }
    }

    fun routeToHomeAfterAuth() {
        redirectHomeAfterSignIn = false
        homeSelectedTab = 0
        screenStack.clear()
        screenStack.add(AppScreen.HOME)
    }

    LaunchedEffect(isEffectiveSignedIn, redirectHomeAfterSignIn) {
        if (isEffectiveSignedIn && redirectHomeAfterSignIn) {
            routeToHomeAfterAuth()
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()

    // Intercept hardware and gesture back navigation when not on Home (drawer closes first if open)
    if (screenStack.size > 1) {
        BackHandler {
            navigateBack()
        }
    }
    BackHandler(enabled = drawerState.isOpen) {
        drawerScope.launch { drawerState.close() }
    }

    fun selectRootNavTab(tab: Int) {
        homeSelectedTab = tab
        screenStack.clear()
        screenStack.add(AppScreen.HOME)
    }

    val isAuthGateLocked = requireSignInOnLaunch && !isEffectiveSignedIn && currentScreen == AppScreen.MEMBERSHIP
    val activeNavTab = when (currentScreen) {
        AppScreen.HOME -> homeSelectedTab
        AppScreen.NOTES -> 5
        AppScreen.MEMBERSHIP -> 4
        AppScreen.PDF_REPORT_PREVIEW -> 3
        else -> -1
    }
    val showGlobalBottomNav = !isAuthGateLocked && currentScreen !in setOf(
        AppScreen.GEAR_DRAWING,
        AppScreen.GEAR_3D,
        AppScreen.REDUCER_3D
    )
    val drawerGesturesEnabled = !isAuthGateLocked && currentScreen !in setOf(
        AppScreen.GEAR_DRAWING,
        AppScreen.GEAR_3D,
        AppScreen.REDUCER_3D
    )
    val showBackgroundLoadingIndicator = isStartupWarmingUp || membershipState.isLoadingProfile

    CompositionLocalProvider(LocalFavoriteRepository provides favoriteRepository) {
        ProvideKaplanLayoutInfo {
            val layoutInfo = LocalKaplanLayoutInfo.current
            val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = drawerGesturesEnabled,
                drawerContent = {
                    KaplanNavigationDrawerSheet(
                        currentScreen = currentScreen,
                        homeSelectedTab = homeSelectedTab,
                        membershipState = membershipState,
                        onSelectHomeTab = { tab -> selectRootNavTab(tab) },
                        onOpenDiscipline = { disc ->
                            activeDiscipline = disc
                            navigateTo(AppScreen.DISCIPLINE_HUB)
                        },
                        onOpenScreen = { screen -> navigateTo(screen) },
                        onOpenMaterialsTab = { tab ->
                            materialsInitialTab = tab.coerceIn(0, 1)
                            navigateTo(AppScreen.MATERIALS)
                        },
                        onOpenAssistant = {
                            assistantInitialTab = 0
                            navigateTo(AppScreen.ASSISTANT)
                        },
                        onCloseDrawer = { drawerScope.launch { drawerState.close() } }
                    )
                }
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KaplanDashboardBg)
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .navigationBarsPadding()
                    .imePadding()
            ) {
            val renderScreenContent: @Composable (Modifier) -> Unit = { contentModifier ->
                Box(modifier = contentModifier) {
            when (currentScreen) {
                AppScreen.HOME -> HomeScreen(
                    repository = repository,
                    favoriteRepository = favoriteRepository,
                    membershipState = membershipState,
                    selectedTab = homeSelectedTab,
                    onTabSelected = { homeSelectedTab = it },
                    noteRepository = noteRepository,
                    dueMaintenanceReminders = dueMaintenanceReminders,
                    embedNavigationChrome = false,
                    onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                    onPreviewPdfReport = { calc ->
                        activePdfPreviewRecord = calc
                        activePdfBundleTitle = calc?.title ?: "Mühendislik Raporu"
                        navigateTo(AppScreen.PDF_REPORT_PREVIEW)
                    },
                    onNavigate = { routeStr ->
                        activeDetailBearingCode = null
                        activeDetailBearingManufacturer = null
                        activeDetailSealCode = null
                        activeDetailSealManufacturer = null
                        mechanicsInitialTab = 0
                        docTransferBearingD = null
                        docTransferBearingOuterD = null
                        docTransferBearingWidth = null
                        docTransferShaftD = null
                        if (routeStr.startsWith("discipline:")) {
                            val discId = routeStr.removePrefix("discipline:")
                            val resolved = PlatformModuleRegistry.findDisciplineById(discId)
                            if (resolved != null) {
                                activeDiscipline = resolved
                                navigateTo(AppScreen.DISCIPLINE_HUB)
                            }
                            return@HomeScreen
                        }
                        val screen = when (routeStr) {
                            "tolerance" -> AppScreen.TOLERANCE
                            "gdt" -> AppScreen.GDT
                            "mechanics" -> AppScreen.MECHANICS
                            "keyway" -> {
                                mechanicsInitialTab = 4
                                AppScreen.MECHANICS
                            }
                            "critical_speed" -> {
                                mechanicsInitialTab = 5
                                AppScreen.MECHANICS
                            }
                            "torsion" -> {
                                mechanicsInitialTab = 6
                                AppScreen.MECHANICS
                            }
                            "bending" -> {
                                mechanicsInitialTab = 7
                                AppScreen.MECHANICS
                            }
                            "materials" -> {
                                materialsInitialTab = 0
                                AppScreen.MATERIALS
                            }
                            "standards" -> {
                                materialsInitialTab = 1
                                AppScreen.MATERIALS
                            }
                            "diagrams" -> AppScreen.DIAGRAMS
                            "unit_converter" -> AppScreen.UNIT_CONVERTER
                            "cylinder" -> AppScreen.CYLINDER
                            "pump" -> AppScreen.PUMP
                            "accumulator" -> AppScreen.ACCUMULATOR
                            "pipe" -> AppScreen.PIPE
                            "hyd_valve_orifice_sizing" -> AppScreen.HYD_VALVE_PNEUMATIC
                            "motor" -> AppScreen.MOTOR
                            "heat" -> {
                                heatInitialTab = 0
                                AppScreen.HEAT
                            }
                            "shared_technical_calcs" -> AppScreen.SHARED_TECHNICAL_CALCS
                            "shared_formula_audit_pack" -> AppScreen.SHARED_REPORT_PACK
                            "assistant",
                            "ai_engine_bridge",
                            "ai_engine_verification_bridge" -> {
                                assistantInitialTab = 0
                                AppScreen.ASSISTANT
                            }
                            "part_recognition" -> {
                                assistantInitialTab = 1
                                AppScreen.ASSISTANT
                            }
                            "pdf_drawing_ai" -> {
                                assistantInitialTab = 2
                                AppScreen.ASSISTANT
                            }
                            "history" -> AppScreen.HISTORY
                            "about" -> AppScreen.ABOUT
                            "gear",
                            "gear_catalog" -> AppScreen.GEAR
                            "gear_drawing" -> AppScreen.GEAR_DRAWING
                            "reducer" -> AppScreen.REDUCER
                            "bearing" -> AppScreen.BEARING
                            "bearing_catalog" -> {
                                catalogInitialMode = CatalogSearchMode.DIMENSION
                                AppScreen.BEARING_CATALOG
                            }
                            "seal_catalog" -> AppScreen.SEAL_CATALOG
                            "pulley_belt" -> AppScreen.PULLEY_BELT
                            "notes" -> AppScreen.NOTES
                            "membership" -> AppScreen.MEMBERSHIP
                            "pdf_report_preview" -> {
                                activePdfPreviewRecord = null
                                activePdfBundleTitle = "Mühendislik Raporu"
                                AppScreen.PDF_REPORT_PREVIEW
                            }
                            "admin_panel" -> AppScreen.ADMIN_PANEL
                            "elec_fundamentals",
                            "elec_cable_sizing",
                            "elec_voltage_drop",
                            "elec_motor",
                            "elec_three_phase",
                            "elec_transformer",
                            "elec_breaker_selection",
                            "elec_power_factor",
                            "elec_power_energy",
                            "elec_resistor_circuit" -> {
                                activeElectricalToolKey = routeStr
                                AppScreen.ELECTRICAL_TOOL
                            }
                            "auto_plc_io",
                            "auto_4_20_ma",
                            "auto_0_10_v",
                            "auto_pid_control",
                            "auto_sensor_scaling",
                            "auto_motor_drive",
                            "auto_encoder_rpm",
                            "auto_relay_contactor",
                            "auto_industrial_comm",
                            "auto_timing" -> {
                                activeAutomationToolKey = routeStr
                                AppScreen.AUTOMATION_TOOL
                            }
                            "mfg_machining_cutting",
                            "mfg_cutting_tools",
                            "mfg_sheet_bending",
                            "mfg_welding_strength",
                            "mfg_production_cost" -> {
                                activeManufacturingToolKey = routeStr
                                AppScreen.MANUFACTURING_TOOL
                            }
                            "maint_oee_mtbf",
                            "maint_vibration_iso10816",
                            "maint_lubrication_equipment",
                            "maint_planning_calendar",
                            "maint_reports_workorders" -> {
                                activeMaintenanceToolKey = routeStr
                                AppScreen.MAINTENANCE_TOOL
                            }
                            "civil_beam_column_statics",
                            "civil_concrete_rebar",
                            "civil_steel_profile",
                            "civil_foundation_soil",
                            "civil_materials_quantity" -> {
                                activeCivilToolKey = routeStr
                                AppScreen.CIVIL_TOOL
                            }
                            else -> AppScreen.HOME
                        }
                        navigateTo(screen)
                    },
                    onOpenFavorite = { fav ->
                        activeDetailBearingCode = null
                        activeDetailBearingManufacturer = null
                        activeDetailSealCode = null
                        activeDetailSealManufacturer = null
                        mechanicsInitialTab = 0
                        when (fav.moduleKey.lowercase()) {
                            "bearing_catalog" -> {
                                catalogInitialMode = CatalogSearchMode.BRAND_AND_TYPE
                                activeDetailBearingCode = fav.targetCode
                                activeDetailBearingManufacturer = fav.targetManufacturer
                                navigateTo(AppScreen.BEARING_CATALOG)
                            }
                            "seal_catalog" -> {
                                activeDetailSealCode = fav.targetCode
                                activeDetailSealManufacturer = fav.targetManufacturer
                                navigateTo(AppScreen.SEAL_CATALOG)
                            }
                            "keyway" -> {
                                mechanicsInitialTab = 4
                                navigateTo(AppScreen.MECHANICS)
                            }
                            "mechanics" -> {
                                mechanicsInitialTab = 0
                                navigateTo(AppScreen.MECHANICS)
                            }
                            "critical_speed" -> {
                                mechanicsInitialTab = 5
                                navigateTo(AppScreen.MECHANICS)
                            }
                            "torsion" -> {
                                mechanicsInitialTab = 6
                                navigateTo(AppScreen.MECHANICS)
                            }
                            "bending" -> {
                                mechanicsInitialTab = 7
                                navigateTo(AppScreen.MECHANICS)
                            }
                            "gear" -> navigateTo(AppScreen.GEAR)
                            "reducer" -> navigateTo(AppScreen.REDUCER)
                            "bearing" -> navigateTo(AppScreen.BEARING)
                            "pulley_belt" -> navigateTo(AppScreen.PULLEY_BELT)
                            "tolerance" -> navigateTo(AppScreen.TOLERANCE)
                            "gdt" -> navigateTo(AppScreen.GDT)
                            "discipline_mechanical" -> {
                                activeDiscipline = EngineeringDiscipline.MECHANICAL
                                navigateTo(AppScreen.DISCIPLINE_HUB)
                            }
                            "materials" -> {
                                materialsInitialTab = 0
                                navigateTo(AppScreen.MATERIALS)
                            }
                            "standards" -> {
                                materialsInitialTab = 1
                                navigateTo(AppScreen.MATERIALS)
                            }
                            "diagrams" -> navigateTo(AppScreen.DIAGRAMS)
                            "unit_converter" -> navigateTo(AppScreen.UNIT_CONVERTER)
                            "pump" -> navigateTo(AppScreen.PUMP)
                            "pipe" -> navigateTo(AppScreen.PIPE)
                            "cylinder" -> navigateTo(AppScreen.CYLINDER)
                            "accumulator" -> navigateTo(AppScreen.ACCUMULATOR)
                            "hyd_valve_orifice_sizing" -> navigateTo(AppScreen.HYD_VALVE_PNEUMATIC)
                            "motor" -> navigateTo(AppScreen.MOTOR)
                            "heat" -> {
                                heatInitialTab = 0
                                navigateTo(AppScreen.HEAT)
                            }
                            "shared_technical_calcs" -> navigateTo(AppScreen.SHARED_TECHNICAL_CALCS)
                            "shared_formula_audit_pack" -> navigateTo(AppScreen.SHARED_REPORT_PACK)
                            "notes" -> navigateTo(AppScreen.NOTES)
                            "assistant",
                            "ai_engine_bridge",
                            "ai_engine_verification_bridge" -> {
                                assistantInitialTab = 0
                                navigateTo(AppScreen.ASSISTANT)
                            }
                            "part_recognition" -> {
                                assistantInitialTab = 1
                                navigateTo(AppScreen.ASSISTANT)
                            }
                            "pdf_drawing_ai" -> {
                                assistantInitialTab = 2
                                navigateTo(AppScreen.ASSISTANT)
                            }
                            "elec_fundamentals",
                            "elec_cable_sizing",
                            "elec_voltage_drop",
                            "elec_motor",
                            "elec_three_phase",
                            "elec_transformer",
                            "elec_breaker_selection",
                            "elec_power_factor",
                            "elec_power_energy",
                            "elec_resistor_circuit" -> {
                                activeElectricalToolKey = fav.moduleKey.lowercase()
                                navigateTo(AppScreen.ELECTRICAL_TOOL)
                            }
                            "auto_plc_io",
                            "auto_4_20_ma",
                            "auto_0_10_v",
                            "auto_pid_control",
                            "auto_sensor_scaling",
                            "auto_motor_drive",
                            "auto_encoder_rpm",
                            "auto_relay_contactor",
                            "auto_industrial_comm",
                            "auto_timing" -> {
                                activeAutomationToolKey = fav.moduleKey.lowercase()
                                navigateTo(AppScreen.AUTOMATION_TOOL)
                            }
                            "mfg_machining_cutting",
                            "mfg_cutting_tools",
                            "mfg_sheet_bending",
                            "mfg_welding_strength",
                            "mfg_production_cost" -> {
                                activeManufacturingToolKey = fav.moduleKey.lowercase()
                                navigateTo(AppScreen.MANUFACTURING_TOOL)
                            }
                            "maint_oee_mtbf",
                            "maint_vibration_iso10816",
                            "maint_lubrication_equipment",
                            "maint_planning_calendar",
                            "maint_reports_workorders" -> {
                                activeMaintenanceToolKey = fav.moduleKey.lowercase()
                                navigateTo(AppScreen.MAINTENANCE_TOOL)
                            }
                            "civil_beam_column_statics",
                            "civil_concrete_rebar",
                            "civil_steel_profile",
                            "civil_foundation_soil",
                            "civil_materials_quantity" -> {
                                activeCivilToolKey = fav.moduleKey.lowercase()
                                navigateTo(AppScreen.CIVIL_TOOL)
                            }
                            else -> navigateTo(AppScreen.HISTORY)
                        }
                    }
                )

                AppScreen.DISCIPLINE_HUB -> DisciplineHubScreen(
                    discipline = activeDiscipline,
                    membershipState = membershipState,
                    favoriteRepository = favoriteRepository,
                    calculationRepository = repository,
                    onNavigateBack = { navigateBack() },
                    onOpenRoute = { targetRoute ->
                        val screen = when (targetRoute) {
                            "tolerance" -> AppScreen.TOLERANCE
                            "gdt" -> AppScreen.GDT
                            "mechanics" -> {
                                mechanicsInitialTab = 0
                                AppScreen.MECHANICS
                            }
                            "keyway" -> {
                                mechanicsInitialTab = 4
                                AppScreen.MECHANICS
                            }
                            "critical_speed" -> {
                                mechanicsInitialTab = 5
                                AppScreen.MECHANICS
                            }
                            "torsion" -> {
                                mechanicsInitialTab = 6
                                AppScreen.MECHANICS
                            }
                            "bending" -> {
                                mechanicsInitialTab = 7
                                AppScreen.MECHANICS
                            }
                            "pdf_report",
                            "pdf_report_preview" -> {
                                activePdfPreviewRecord = null
                                activePdfBundleTitle = "Makine ve Mekanik Rapor Önizleme"
                                AppScreen.PDF_REPORT_PREVIEW
                            }
                            "reports" -> {
                                homeSelectedTab = 3
                                AppScreen.HOME
                            }
                            "materials" -> {
                                materialsInitialTab = 0
                                AppScreen.MATERIALS
                            }
                            "standards" -> {
                                materialsInitialTab = 1
                                AppScreen.MATERIALS
                            }
                            "diagrams" -> AppScreen.DIAGRAMS
                            "unit_converter" -> AppScreen.UNIT_CONVERTER
                            "cylinder" -> AppScreen.CYLINDER
                            "pump" -> AppScreen.PUMP
                            "accumulator" -> AppScreen.ACCUMULATOR
                            "pipe" -> AppScreen.PIPE
                            "hyd_valve_orifice_sizing" -> AppScreen.HYD_VALVE_PNEUMATIC
                            "motor" -> AppScreen.MOTOR
                            "heat" -> {
                                heatInitialTab = 0
                                AppScreen.HEAT
                            }
                            "shared_technical_calcs" -> AppScreen.SHARED_TECHNICAL_CALCS
                            "shared_formula_audit_pack" -> AppScreen.SHARED_REPORT_PACK
                            "assistant",
                            "ai_engine_bridge",
                            "ai_engine_verification_bridge" -> {
                                assistantInitialTab = 0
                                AppScreen.ASSISTANT
                            }
                            "part_recognition" -> {
                                assistantInitialTab = 1
                                AppScreen.ASSISTANT
                            }
                            "pdf_drawing_ai" -> {
                                assistantInitialTab = 2
                                AppScreen.ASSISTANT
                            }
                            "history" -> AppScreen.HISTORY
                            "gear" -> AppScreen.GEAR
                            "reducer" -> AppScreen.REDUCER
                            "bearing" -> AppScreen.BEARING
                            "bearing_catalog" -> {
                                catalogInitialMode = CatalogSearchMode.DIMENSION
                                AppScreen.BEARING_CATALOG
                            }
                            "seal_catalog" -> AppScreen.SEAL_CATALOG
                            "pulley_belt" -> AppScreen.PULLEY_BELT
                            "notes" -> AppScreen.NOTES
                            "elec_fundamentals",
                            "elec_cable_sizing",
                            "elec_voltage_drop",
                            "elec_motor",
                            "elec_three_phase",
                            "elec_transformer",
                            "elec_breaker_selection",
                            "elec_power_factor",
                            "elec_power_energy",
                            "elec_resistor_circuit" -> {
                                activeElectricalToolKey = targetRoute
                                AppScreen.ELECTRICAL_TOOL
                            }
                            "auto_plc_io",
                            "auto_4_20_ma",
                            "auto_0_10_v",
                            "auto_pid_control",
                            "auto_sensor_scaling",
                            "auto_motor_drive",
                            "auto_encoder_rpm",
                            "auto_relay_contactor",
                            "auto_industrial_comm",
                            "auto_timing" -> {
                                activeAutomationToolKey = targetRoute
                                AppScreen.AUTOMATION_TOOL
                            }
                            "mfg_machining_cutting",
                            "mfg_cutting_tools",
                            "mfg_sheet_bending",
                            "mfg_welding_strength",
                            "mfg_production_cost" -> {
                                activeManufacturingToolKey = targetRoute
                                AppScreen.MANUFACTURING_TOOL
                            }
                            "maint_oee_mtbf",
                            "maint_vibration_iso10816",
                            "maint_lubrication_equipment",
                            "maint_planning_calendar",
                            "maint_reports_workorders" -> {
                                activeMaintenanceToolKey = targetRoute
                                AppScreen.MAINTENANCE_TOOL
                            }
                            "civil_beam_column_statics",
                            "civil_concrete_rebar",
                            "civil_steel_profile",
                            "civil_foundation_soil",
                            "civil_materials_quantity" -> {
                                activeCivilToolKey = targetRoute
                                AppScreen.CIVIL_TOOL
                            }
                            else -> null
                        }
                        if (screen != null) {
                            navigateTo(screen)
                        }
                    }
                )

                AppScreen.TOLERANCE -> ToleranceScreen(
                    repository = repository,
                    onNavigateBack = { navigateBack() }
                )

                AppScreen.GDT -> GdtScreen(
                    onNavigateBack = { navigateBack() }
                )

                AppScreen.MECHANICS -> MechanicsScreen(
                    repository = repository,
                    keywayRepository = keywayRepository,
                    initialTab = mechanicsInitialTab,
                    initialShaftDiameterMm = docTransferShaftD,
                    onOpenGuide = { navigateTo(AppScreen.DIAGRAMS) },
                    onNavigateBack = { navigateBack() }
                )

            AppScreen.MATERIALS -> MaterialLibraryScreen(
                onNavigateBack = { navigateBack() },
                noteRepository = noteRepository,
                initialTab = materialsInitialTab
            )

            AppScreen.DIAGRAMS -> DiagramsScreen(
                onNavigateBack = { navigateBack() }
            )

            AppScreen.UNIT_CONVERTER -> UnitConverterScreen(
                onNavigateBack = { navigateBack() }
            )

            AppScreen.CYLINDER -> CylinderScreen(
                repository = repository,
                onNavigateBack = { navigateBack() }
            )

            AppScreen.PUMP -> PumpScreen(
                repository = repository,
                onNavigateBack = { navigateBack() }
            )

            AppScreen.ACCUMULATOR -> AccumulatorScreen(
                repository = repository,
                onNavigateBack = { navigateBack() }
            )

            AppScreen.PIPE -> PipeScreen(
                repository = repository,
                onNavigateBack = { navigateBack() }
            )

            AppScreen.HYD_VALVE_PNEUMATIC -> ValveAndPneumaticAirScreen(
                repository = repository,
                noteRepository = noteRepository,
                onOpenUnitConverter = { navigateTo(AppScreen.UNIT_CONVERTER) },
                onAskKaplanAi = { prompt ->
                    assistantPrefillQuestion = prompt
                    assistantInitialTab = 0
                    navigateTo(AppScreen.ASSISTANT)
                },
                onNavigateBack = { navigateBack() }
            )

            AppScreen.MOTOR -> MotorScreen(
                repository = repository,
                onNavigateBack = { navigateBack() }
            )

            AppScreen.HEAT -> HeatScreen(
                repository = repository,
                initialTab = heatInitialTab,
                onNavigateBack = { navigateBack() }
            )

            AppScreen.ASSISTANT -> AssistantScreen(
                onNavigateBack = { navigateBack() },
                bearingCatalogRepository = catalogRepository,
                sealCatalogRepository = sealRepository,
                aiConversationRepository = aiConversationRepository,
                noteRepository = noteRepository,
                calculationRepository = repository,
                favoriteRepository = favoriteRepository,
                currentOwnerUid = membershipState.currentUid,
                aiCapacityConfig = membershipState.aiCapacityConfig,
                initialModeTab = assistantInitialTab,
                prefillQuestion = assistantPrefillQuestion,
                onPrefillConsumed = { assistantPrefillQuestion = null },
                canUseCloudAi = {
                    when {
                        membershipState.isSuspended ->
                            "Hesabınız yönetici tarafından geçici olarak askıya alınmıştır. Bulut KAPLAN AI erişimi durduruldu; yerel hesaplama modüllerini kullanmaya devam edebilirsiniz."
                        !membershipState.aiCapacityConfig.aiServiceEnabled ->
                            membershipState.aiCapacityConfig.providerStatusNote.ifBlank {
                                "KAPLAN AI servisi sağlayıcı bakımı nedeniyle geçici olarak devre dışıdır."
                            }
                        else -> null
                    }
                },
                onAiTelemetryEvent = { feature, status, latencyMs, summary, errorMsg ->
                    membershipViewModel.logAiInteractionIfSignedIn(
                        feature = feature,
                        status = status,
                        latencyMs = latencyMs,
                        summary = summary,
                        errorMessage = errorMsg,
                        moduleForError = "kaplan_ai_$feature",
                        errorCode = if (status == AiUsageLog.STATUS_ERROR) "AI_REQUEST_FAILED" else null
                    )
                },
                onNavigateToRoute = { targetRoute ->
                    activeDetailBearingCode = null
                    activeDetailBearingManufacturer = null
                    activeDetailSealCode = null
                    activeDetailSealManufacturer = null
                    docTransferBearingD = null
                    docTransferBearingOuterD = null
                    docTransferBearingWidth = null
                    docTransferShaftD = null
                    when (targetRoute) {
                        "bearing_catalog" -> {
                            catalogInitialMode = CatalogSearchMode.DIMENSION
                            navigateTo(AppScreen.BEARING_CATALOG)
                        }
                        "bearing" -> navigateTo(AppScreen.BEARING)
                        "seal_catalog" -> navigateTo(AppScreen.SEAL_CATALOG)
                        "gear" -> navigateTo(AppScreen.GEAR)
                        "pulley_belt" -> navigateTo(AppScreen.PULLEY_BELT)
                        "tolerance" -> navigateTo(AppScreen.TOLERANCE)
                        "gdt" -> navigateTo(AppScreen.GDT)
                        "materials" -> {
                            materialsInitialTab = 0
                            navigateTo(AppScreen.MATERIALS)
                        }
                        "standards" -> {
                            materialsInitialTab = 1
                            navigateTo(AppScreen.MATERIALS)
                        }
                        "diagrams" -> navigateTo(AppScreen.DIAGRAMS)
                        "unit_converter" -> navigateTo(AppScreen.UNIT_CONVERTER)
                        "heat" -> {
                            heatInitialTab = 0
                            navigateTo(AppScreen.HEAT)
                        }
                        "history" -> navigateTo(AppScreen.HISTORY)
                        "shared_technical_calcs" -> navigateTo(AppScreen.SHARED_TECHNICAL_CALCS)
                        "shared_formula_audit_pack" -> navigateTo(AppScreen.SHARED_REPORT_PACK)
                        "notes" -> navigateTo(AppScreen.NOTES)
                        "keyway" -> {
                            mechanicsInitialTab = 4
                            navigateTo(AppScreen.MECHANICS)
                        }
                        "mechanics" -> {
                            mechanicsInitialTab = 0
                            navigateTo(AppScreen.MECHANICS)
                        }
                        "critical_speed" -> {
                            mechanicsInitialTab = 5
                            navigateTo(AppScreen.MECHANICS)
                        }
                        "torsion" -> {
                            mechanicsInitialTab = 6
                            navigateTo(AppScreen.MECHANICS)
                        }
                        "bending" -> {
                            mechanicsInitialTab = 7
                            navigateTo(AppScreen.MECHANICS)
                        }
                        "pump" -> navigateTo(AppScreen.PUMP)
                        "cylinder" -> navigateTo(AppScreen.CYLINDER)
                        "pipe" -> navigateTo(AppScreen.PIPE)
                        "accumulator" -> navigateTo(AppScreen.ACCUMULATOR)
                        "hyd_valve_orifice_sizing" -> navigateTo(AppScreen.HYD_VALVE_PNEUMATIC)
                        "motor" -> navigateTo(AppScreen.MOTOR)
                        "reducer" -> navigateTo(AppScreen.REDUCER)
                        "elec_fundamentals",
                        "elec_cable_sizing",
                        "elec_voltage_drop",
                        "elec_motor",
                        "elec_three_phase",
                        "elec_transformer",
                        "elec_breaker_selection",
                        "elec_power_factor",
                        "elec_power_energy",
                        "elec_resistor_circuit" -> {
                            activeElectricalToolKey = targetRoute
                            navigateTo(AppScreen.ELECTRICAL_TOOL)
                        }
                        "auto_plc_io",
                        "auto_4_20_ma",
                        "auto_0_10_v",
                        "auto_pid_control",
                        "auto_sensor_scaling",
                        "auto_motor_drive",
                        "auto_encoder_rpm",
                        "auto_relay_contactor",
                        "auto_industrial_comm",
                        "auto_timing" -> {
                            activeAutomationToolKey = targetRoute
                            navigateTo(AppScreen.AUTOMATION_TOOL)
                        }
                        "mfg_machining_cutting",
                        "mfg_cutting_tools",
                        "mfg_sheet_bending",
                        "mfg_welding_strength",
                        "mfg_production_cost" -> {
                            activeManufacturingToolKey = targetRoute
                            navigateTo(AppScreen.MANUFACTURING_TOOL)
                        }
                        "maint_oee_mtbf",
                        "maint_vibration_iso10816",
                        "maint_lubrication_equipment",
                        "maint_planning_calendar",
                        "maint_reports_workorders" -> {
                            activeMaintenanceToolKey = targetRoute
                            navigateTo(AppScreen.MAINTENANCE_TOOL)
                        }
                        "civil_beam_column_statics",
                        "civil_concrete_rebar",
                        "civil_steel_profile",
                        "civil_foundation_soil",
                        "civil_materials_quantity" -> {
                            activeCivilToolKey = targetRoute
                            navigateTo(AppScreen.CIVIL_TOOL)
                        }
                        else -> Unit
                    }
                },
                onTransferDocProposal = { proposal ->
                    activeDetailBearingCode = null
                    activeDetailBearingManufacturer = null
                    activeDetailSealCode = null
                    activeDetailSealManufacturer = null
                    docTransferBearingD = null
                    docTransferBearingOuterD = null
                    docTransferBearingWidth = null
                    docTransferShaftD = null

                    val numericParams: Map<String, Double?> = proposal.extractedParameters.associate { (key, raw) ->
                        val parsed = Regex("""(\d+(?:[.,]\d+)?)""")
                            .find(raw)
                            ?.groupValues
                            ?.getOrNull(1)
                            ?.replace(',', '.')
                            ?.toDoubleOrNull()
                        key to parsed
                    }
                    when (proposal.targetRoute) {
                        "bearing_catalog" -> {
                            catalogInitialMode = CatalogSearchMode.DIMENSION
                            docTransferBearingD = proposal.prefillBearingD
                                ?: numericParams["İç Çap (d)"]
                                ?: numericParams["d"]
                                ?: numericParams["Çıkarılan Çap"]
                            docTransferBearingOuterD = proposal.prefillBearingOuterD
                                ?: numericParams["Dış Çap (D)"]
                                ?: numericParams["D"]
                            docTransferBearingWidth = proposal.prefillBearingWidth
                                ?: numericParams["Genişlik (B)"]
                                ?: numericParams["B"]
                            navigateTo(AppScreen.BEARING_CATALOG)
                        }
                        "seal_catalog" -> navigateTo(AppScreen.SEAL_CATALOG)
                        "gear" -> navigateTo(AppScreen.GEAR)
                        "pulley_belt" -> navigateTo(AppScreen.PULLEY_BELT)
                        "keyway" -> {
                            docTransferShaftD = proposal.prefillShaftDiameterMm
                                ?: numericParams["Mil Çapı (d)"]
                                ?: numericParams["Mil Çapı"]
                                ?: numericParams["d"]
                                ?: numericParams.values.firstOrNull { it != null && it in 6.0..500.0 }
                            mechanicsInitialTab = 4
                            navigateTo(AppScreen.MECHANICS)
                        }
                        "mechanics" -> {
                            docTransferShaftD = proposal.prefillShaftDiameterMm
                                ?: numericParams["Mil Çapı (d)"]
                                ?: numericParams["Mil Çapı"]
                                ?: numericParams["d"]
                                ?: numericParams.values.firstOrNull { it != null && it in 6.0..500.0 }
                            mechanicsInitialTab = 1
                            navigateTo(AppScreen.MECHANICS)
                        }
                        "cylinder" -> navigateTo(AppScreen.CYLINDER)
                        "elec_cable_sizing" -> {
                            activeElectricalToolKey = "elec_cable_sizing"
                            navigateTo(AppScreen.ELECTRICAL_TOOL)
                        }
                        "auto_plc_io" -> {
                            activeAutomationToolKey = "auto_plc_io"
                            navigateTo(AppScreen.AUTOMATION_TOOL)
                        }
                        "civil_steel_profile" -> {
                            activeCivilToolKey = "civil_steel_profile"
                            navigateTo(AppScreen.CIVIL_TOOL)
                        }
                        else -> Unit
                    }
                }
            )

            AppScreen.HISTORY -> HistoryScreen(
                repository = repository,
                onNavigateBack = { navigateBack() },
                onPreviewPdf = { calc ->
                    activePdfPreviewRecord = calc
                    activePdfBundleTitle = calc.title
                    navigateTo(AppScreen.PDF_REPORT_PREVIEW)
                },
                onNavigateToRoute = { targetRoute ->
                    activeDetailBearingCode = null
                    activeDetailBearingManufacturer = null
                    activeDetailSealCode = null
                    activeDetailSealManufacturer = null
                    docTransferBearingD = null
                    docTransferBearingOuterD = null
                    docTransferBearingWidth = null
                    docTransferShaftD = null
                    when (targetRoute) {
                        "bearing_catalog" -> {
                            catalogInitialMode = CatalogSearchMode.DIMENSION
                            navigateTo(AppScreen.BEARING_CATALOG)
                        }
                        "bearing" -> navigateTo(AppScreen.BEARING)
                        "seal_catalog" -> navigateTo(AppScreen.SEAL_CATALOG)
                        "gear" -> navigateTo(AppScreen.GEAR)
                        "pulley_belt" -> navigateTo(AppScreen.PULLEY_BELT)
                        "tolerance" -> navigateTo(AppScreen.TOLERANCE)
                        "gdt" -> navigateTo(AppScreen.GDT)
                        "materials" -> {
                            materialsInitialTab = 0
                            navigateTo(AppScreen.MATERIALS)
                        }
                        "standards" -> {
                            materialsInitialTab = 1
                            navigateTo(AppScreen.MATERIALS)
                        }
                        "diagrams" -> navigateTo(AppScreen.DIAGRAMS)
                        "unit_converter" -> navigateTo(AppScreen.UNIT_CONVERTER)
                        "heat" -> {
                            heatInitialTab = 0
                            navigateTo(AppScreen.HEAT)
                        }
                        "history" -> navigateTo(AppScreen.HISTORY)
                        "shared_technical_calcs" -> navigateTo(AppScreen.SHARED_TECHNICAL_CALCS)
                        "shared_formula_audit_pack" -> navigateTo(AppScreen.SHARED_REPORT_PACK)
                        "notes" -> navigateTo(AppScreen.NOTES)
                        "keyway" -> {
                            mechanicsInitialTab = 4
                            navigateTo(AppScreen.MECHANICS)
                        }
                        "mechanics" -> {
                            mechanicsInitialTab = 0
                            navigateTo(AppScreen.MECHANICS)
                        }
                        "critical_speed" -> {
                            mechanicsInitialTab = 5
                            navigateTo(AppScreen.MECHANICS)
                        }
                        "torsion" -> {
                            mechanicsInitialTab = 6
                            navigateTo(AppScreen.MECHANICS)
                        }
                        "bending" -> {
                            mechanicsInitialTab = 7
                            navigateTo(AppScreen.MECHANICS)
                        }
                        "pump" -> navigateTo(AppScreen.PUMP)
                        "cylinder" -> navigateTo(AppScreen.CYLINDER)
                        "pipe" -> navigateTo(AppScreen.PIPE)
                        "accumulator" -> navigateTo(AppScreen.ACCUMULATOR)
                        "hyd_valve_orifice_sizing" -> navigateTo(AppScreen.HYD_VALVE_PNEUMATIC)
                        "motor" -> navigateTo(AppScreen.MOTOR)
                        "reducer" -> navigateTo(AppScreen.REDUCER)
                        "elec_fundamentals",
                        "elec_cable_sizing",
                        "elec_voltage_drop",
                        "elec_motor",
                        "elec_three_phase",
                        "elec_transformer",
                        "elec_breaker_selection",
                        "elec_power_factor",
                        "elec_power_energy",
                        "elec_resistor_circuit" -> {
                            activeElectricalToolKey = targetRoute
                            navigateTo(AppScreen.ELECTRICAL_TOOL)
                        }
                        "auto_plc_io",
                        "auto_4_20_ma",
                        "auto_0_10_v",
                        "auto_pid_control",
                        "auto_sensor_scaling",
                        "auto_motor_drive",
                        "auto_encoder_rpm",
                        "auto_relay_contactor",
                        "auto_industrial_comm",
                        "auto_timing" -> {
                            activeAutomationToolKey = targetRoute
                            navigateTo(AppScreen.AUTOMATION_TOOL)
                        }
                        "mfg_machining_cutting",
                        "mfg_cutting_tools",
                        "mfg_sheet_bending",
                        "mfg_welding_strength",
                        "mfg_production_cost" -> {
                            activeManufacturingToolKey = targetRoute
                            navigateTo(AppScreen.MANUFACTURING_TOOL)
                        }
                        "maint_oee_mtbf",
                        "maint_vibration_iso10816",
                        "maint_lubrication_equipment",
                        "maint_planning_calendar",
                        "maint_reports_workorders" -> {
                            activeMaintenanceToolKey = targetRoute
                            navigateTo(AppScreen.MAINTENANCE_TOOL)
                        }
                        "civil_beam_column_statics",
                        "civil_concrete_rebar",
                        "civil_steel_profile",
                        "civil_foundation_soil",
                        "civil_materials_quantity" -> {
                            activeCivilToolKey = targetRoute
                            navigateTo(AppScreen.CIVIL_TOOL)
                        }
                        else -> Unit
                    }
                }
            )

            AppScreen.ABOUT -> AboutScreen(
                onNavigateBack = { navigateBack() }
            )

            AppScreen.GEAR -> GearScreen(
                repository = repository,
                onNavigateBack = { navigateBack() },
                onOpenDrawing = { params ->
                    activeGearDrawingParams = params
                    navigateTo(AppScreen.GEAR_DRAWING)
                },
                onOpen3D = { params ->
                    activeGear3DParams = params
                    navigateTo(AppScreen.GEAR_3D)
                }
            )

            AppScreen.GEAR_DRAWING -> {
                activeGearDrawingParams?.let { params ->
                    GearDrawingScreen(
                        params = params,
                        onNavigateBack = { navigateBack() }
                    )
                } ?: run {
                    navigateBack()
                }
            }

            AppScreen.GEAR_3D -> {
                activeGear3DParams?.let { params ->
                    Gear3DScreen(
                        params = params,
                        repository = repository,
                        onNavigateBack = { navigateBack() }
                    )
                } ?: run {
                    navigateBack()
                }
            }

            AppScreen.REDUCER -> ReducerScreen(
                repository = repository,
                onNavigateBack = { navigateBack() },
                onOpen3D = { params ->
                    activeReducer3DParams = params
                    navigateTo(AppScreen.REDUCER_3D)
                }
            )

            AppScreen.REDUCER_3D -> {
                activeReducer3DParams?.let { params ->
                    Reducer3DScreen(
                        params = params,
                        repository = repository,
                        onNavigateBack = { navigateBack() }
                    )
                } ?: run {
                    navigateBack()
                }
            }

            AppScreen.BEARING -> BearingScreen(
                repository = repository,
                onNavigateBack = { navigateBack() },
                onOpenCatalog = {
                    activeDetailBearingCode = null
                    activeDetailBearingManufacturer = null
                    catalogInitialMode = CatalogSearchMode.BRAND_AND_TYPE
                    navigateTo(AppScreen.BEARING_CATALOG)
                },
                onOpenDimensionFinder = {
                    activeDetailBearingCode = null
                    activeDetailBearingManufacturer = null
                    catalogInitialMode = CatalogSearchMode.DIMENSION
                    navigateTo(AppScreen.BEARING_CATALOG)
                },
                catalogBearing = activeCatalogBearing,
                bearingCatalogRepository = catalogRepository
            )

            AppScreen.BEARING_CATALOG -> BearingCatalogScreen(
                catalogRepository = catalogRepository,
                favoriteRepository = favoriteRepository,
                onNavigateBack = { navigateBack() },
                onSelectForCalculation = { bearing ->
                    activeCatalogBearing = bearing
                    navigateTo(AppScreen.BEARING)
                },
                initialSearchMode = catalogInitialMode,
                initialSelectedBearingCode = activeDetailBearingCode,
                initialSelectedManufacturer = activeDetailBearingManufacturer,
                initialDimD = docTransferBearingD,
                initialDimOuterD = docTransferBearingOuterD,
                initialDimWidthB = docTransferBearingWidth
            )

            AppScreen.SEAL_CATALOG -> SealCatalogScreen(
                sealRepository = sealRepository,
                favoriteRepository = favoriteRepository,
                onNavigateBack = { navigateBack() },
                initialSelectedSealCode = activeDetailSealCode,
                initialSelectedManufacturer = activeDetailSealManufacturer
            )

            AppScreen.PULLEY_BELT -> PulleyBeltScreen(
                repository = repository,
                onNavigateBack = { navigateBack() }
            )

            AppScreen.NOTES -> NotesScreen(
                noteRepository = noteRepository,
                onNavigateBack = { navigateBack() }
            )

            AppScreen.MEMBERSHIP -> MembershipScreen(
                uiState = membershipState,
                onNavigateBack = {
                    if (isAuthGateLocked) {
                        routeToHomeAfterAuth()
                    } else {
                        navigateBack()
                    }
                },
                onOpenAdminPanel = {
                    if (membershipState.isAdmin) {
                        navigateTo(AppScreen.ADMIN_PANEL)
                    }
                },
                onUpdateProfile = { name, prof, comp ->
                    membershipViewModel.updateProfile(name, prof, comp)
                },
                onRequestDeletion = { reason ->
                    membershipViewModel.requestAccountDeletion(reason)
                },
                onCancelDeletion = {
                    membershipViewModel.cancelAccountDeletionRequest()
                },
                onAuthFeedback = { status, err ->
                    membershipViewModel.setStatusOrError(status, err)
                },
                onSignInSuccess = {
                    routeToHomeAfterAuth()
                },
                onSelectNavTab = { tab ->
                    selectRootNavTab(tab)
                },
                showEmbeddedBottomBar = false
            )

            AppScreen.ADMIN_PANEL -> AdminPanelScreen(
                isAuthorizedAdmin = membershipState.isAdmin,
                currentUid = membershipState.currentUid,
                onNavigateBack = { navigateBack() }
            )

            AppScreen.ELECTRICAL_TOOL -> ElectricalToolScreen(
                initialToolKey = activeElectricalToolKey,
                repository = repository,
                onNavigateBack = { navigateBack() }
            )

            AppScreen.AUTOMATION_TOOL -> AutomationToolScreen(
                initialToolKey = activeAutomationToolKey,
                repository = repository,
                onNavigateBack = { navigateBack() }
            )

            AppScreen.MANUFACTURING_TOOL -> ManufacturingToolScreen(
                initialToolKey = activeManufacturingToolKey,
                repository = repository,
                noteRepository = noteRepository,
                onOpenUnitConverter = { navigateTo(AppScreen.UNIT_CONVERTER) },
                onAskKaplanAi = { prompt ->
                    assistantPrefillQuestion = prompt
                    assistantInitialTab = 0
                    navigateTo(AppScreen.ASSISTANT)
                },
                onNavigateBack = { navigateBack() }
            )

            AppScreen.MAINTENANCE_TOOL -> MaintenanceToolScreen(
                initialToolKey = activeMaintenanceToolKey,
                repository = repository,
                maintenanceRepository = maintenanceRepository,
                ownerUid = membershipState.currentUid,
                noteRepository = noteRepository,
                onOpenUnitConverter = { navigateTo(AppScreen.UNIT_CONVERTER) },
                onAskKaplanAi = { prompt ->
                    assistantPrefillQuestion = prompt
                    assistantInitialTab = 0
                    navigateTo(AppScreen.ASSISTANT)
                },
                onNavigateBack = { navigateBack() }
            )

            AppScreen.CIVIL_TOOL -> CivilToolScreen(
                initialToolKey = activeCivilToolKey,
                repository = repository,
                noteRepository = noteRepository,
                onOpenUnitConverter = { navigateTo(AppScreen.UNIT_CONVERTER) },
                onAskKaplanAi = { prompt ->
                    assistantPrefillQuestion = prompt
                    assistantInitialTab = 0
                    navigateTo(AppScreen.ASSISTANT)
                },
                onNavigateBack = { navigateBack() }
            )

            AppScreen.SHARED_TECHNICAL_CALCS -> SharedTechnicalCalcsScreen(
                repository = repository,
                noteRepository = noteRepository,
                onOpenTolerance = { navigateTo(AppScreen.TOLERANCE) },
                onOpenThermalExpansion = {
                    heatInitialTab = 1
                    navigateTo(AppScreen.HEAT)
                },
                onOpenUnitConverter = { navigateTo(AppScreen.UNIT_CONVERTER) },
                onAskKaplanAi = { prompt ->
                    assistantPrefillQuestion = prompt
                    assistantInitialTab = 0
                    navigateTo(AppScreen.ASSISTANT)
                },
                onNavigateBack = { navigateBack() }
            )

            AppScreen.SHARED_REPORT_PACK -> SharedReportPackScreen(
                repository = repository,
                noteRepository = noteRepository,
                onNavigateBack = { navigateBack() }
            )

            AppScreen.PDF_REPORT_PREVIEW -> {
                val previewUserDisplayName = if (membershipState.isSignedIn) {
                    membershipState.profile?.displayName?.ifBlank { membershipState.authDisplayName }
                        ?: membershipState.authDisplayName.ifBlank { "KAPLAN Üyesi" }
                } else {
                    "Misafir Kullanıcı"
                }
                PdfReportPreviewScreen(
                    record = activePdfPreviewRecord,
                    bundleTitle = activePdfBundleTitle,
                    userDisplayName = previewUserDisplayName,
                    onToggleFavorite = { calc, nextFav ->
                        repository.setFavorite(calc.id, nextFav)
                        if (activePdfPreviewRecord?.id == calc.id) {
                            activePdfPreviewRecord = calc.copy(isFavorite = nextFav)
                        }
                    },
                    onNavigateBack = { navigateBack() }
                )
            }
            }
                }
            }

            if (layoutInfo.useNavigationRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    KaplanNavigationRail(
                        selectedTab = activeNavTab,
                        onTabSelected = { selectRootNavTab(it) }
                    )
                    renderScreenContent(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    renderScreenContent(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                    if (showGlobalBottomNav && !isImeVisible) {
                        KaplanBottomNavigationBar(
                            selectedTab = activeNavTab,
                            onTabSelected = { selectRootNavTab(it) }
                        )
                    }
                }
            }

            if (showBackgroundLoadingIndicator) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = KaplanDashboardCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, KaplanDashboardAccentPrimary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 80.dp)
                        .testTag("startup_background_loading_indicator")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = KaplanDashboardAccentPrimary
                        )
                        Text(
                            text = "Veriler hazırlanıyor...",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            }
            }
        }
    }
}
