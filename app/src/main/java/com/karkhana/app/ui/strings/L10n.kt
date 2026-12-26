package com.karkhana.app.ui.strings

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLang(val code: String) {
    EN("en"),
    HI("hi")
}

/** Interface (not data class) so >255 localized strings never hit the JVM/ART 255-arg method limit. */
interface Strings {
    val lang: AppLang
    val appName: String
    val activeSites: String
    val presentToday: String
    val netBalance: String
    val sites: String
    val workers: String
    val machines: String
    val godown: String
    val hisab: String
    val info: String
    val settings: String
    val allWorkers: String
    val allMachines: String
    val quickAction: String
    val addSite: String
    val editSite: String
    val addWorker: String
    val editWorker: String
    val addMachine: String
    val editMachine: String
    val moveMachine: String
    val addConsumable: String
    val addPayment: String
    val recordExpense: String
    val markAttendance: String
    val markAllPresent: String
    val today: String
    val yesterday: String
    val present: String
    val halfDay: String
    val absent: String
    val unmarked: String
    val statusActive: String
    val statusOnHold: String
    val statusCompleted: String
    val machineWorking: String
    val machineNeedsMaint: String
    val machineUnderRepair: String
    val machineOutOfOrder: String
    val siteName: String
    val location: String
    val clientName: String
    val clientPhone: String
    val workType: String
    val notes: String
    val name: String
    val phone: String
    val roleTag: String
    val dailyWage: String
    val effectiveFrom: String
    val assignSite: String
    val unassigned: String
    val machineName: String
    val machineType: String
    val serialTag: String
    val machineState: String
    val currentLocation: String
    val fromLocation: String
    val toLocation: String
    val transferHistory: String
    val consumables: String
    val added: String
    val used: String
    val left: String
    val itemName: String
    val unit: String
    val quantity: String
    val optionalCost: String
    val logPurchaseExpense: String
    val returnsIncome: String
    val wagesEarned: String
    val otherExpenses: String
    val totalCommitted: String
    val actualCashOut: String
    val workerPendingDue: String
    val cashInHand: String
    val profitLoss: String
    val actuallyPaid: String
    val advances: String
    val settlements: String
    val paymentType: String
    val clientReturn: String
    val workerAdvance: String
    val wageSettlement: String
    val materialConsumable: String
    val transport: String
    val foodMisc: String
    val machineRepair: String
    val amount: String
    val date: String
    val paymentMode: String
    val modeCash: String
    val modeUpi: String
    val modeBank: String
    val modeCheque: String
    val paidToFrom: String
    val phoneUpiNumber: String
    val paidByTag: String
    val refOrNote: String
    val receiptPhoto: String
    val camera: String
    val gallery: String
    val removePhoto: String
    val save: String
    val cancel: String
    val delete: String
    val confirmDelete: String
    val sharePdf: String
    val shareImage: String
    val shareSlip: String
    val shareSiteReport: String
    val backupZip: String
    val restoreZip: String
    val backupRestoreTitle: String
    val backupDesc: String
    val customTagsTitle: String
    val roleTagsLabel: String
    val paidByTagsLabel: String
    val addTagHint: String
    val language: String
    val storageUsed: String
    val noSitesYet: String
    val noWorkersYet: String
    val noMachinesYet: String
    val noConsumablesYet: String
    val noPaymentsYet: String
    val noTransfersYet: String
    val wageHistory: String
    val updateWage: String
    val undo: String
    val attendanceSaved: String
    val backupSuccess: String
    val restoreSuccess: String
    val backupFailed: String
    val restoreFailed: String
    val searchHint: String
    val searchAllHint: String
    val allFilter: String
    val workerDaysSummary: String
    val pendingLabel: String
    val balanceDue: String
    val siteDetails: String
    val changeStatus: String
    val photo: String
    val close: String
    val siteFallback: String
    val perDay: String
    val allTime: String
    val notFound: String
    val noMatchingResults: String
    val clearFilter: String
    val confirmRestore: String
    val confirmDeleteSiteWarn: String
    val confirmDeleteWorkerWarn: String
    val cantDeleteSiteHasHistory: String
    val deletePaymentLinkedWarn: String
    val shareError: String
    val invalidDate: String
    val invalidAmount: String
    val invalidQty: String
    val costNeedsQty: String
    val pickWorkerHint: String
    val noWorkersHint: String
    val back: String
    val prev: String
    val next: String
    val remove: String
    val start: String
    val editPayment: String
    val lastBackup: String
    val databaseLabel: String
    val photosLabel: String
    val saving: String
    val insufficientStock: String
    val futureDateWarn: String
    val unsavedChanges: String
    val deleteTagConfirm: String
    val backupCreatedShare: String
    val weekdayHeaders: List<String>
    val presentShort: String
    val halfShort: String
    val absentShort: String
    val onlyOneLocation: String
    val clearSearch: String
    val selectDate: String
    val restore: String
    val discard: String
    val keepEditing: String
    val loading: String
    val toggleLangDesc: String
    val offlineBadge: String
    val actionFailed: String
    val partyShopName: String
    val pickExistingWorker: String
    val createNewWorker: String
    val moveHere: String
    val addToSite: String
    val noOtherWorkers: String
    val futureAttendanceBlocked: String
    val themeTitle: String
    val themeLight: String
    val themeDark: String
    val themeSystem: String
    val toggleThemeDesc: String
    val spentOnWorkers: String
    val spentOnMaterialMachines: String
    val totalSiteCost: String
    val paymentReceived: String
    val paidLabel: String
    val stillToGive: String
    val photoSaved: String
    val moveShort: String
    val presentPill: String
    val halfPill: String
    val absentPill: String
    val markedAt: String
    val viewSite: String
    val addedToSite: String
    val overallTab: String
    val overallMoneyTitle: String
    val bySiteBreakdown: String
    val startedLabel: String
    val dayOne: String
    val daysRunningSuffix: String
    val workPhotos: String
    val addWorkPhoto: String
    val noPhotosYet: String
    val captionOptional: String
    val statusArchived: String
    val archiveSite: String
    val restoreSite: String
    val archivedSites: String
    val siteArchivedMsg: String
    val siteRestoredMsg: String
    val rateCardTitle: String
    val rateCardHint: String
    val defaultRateLabel: String
    val addRateItem: String
    val autoRateApplied: String
    val edit: String
    val privacyHiddenHint: String
    val doubleTapToHide: String
    val holdToRepeatHint: String
    val workerBonus: String
    val workerDeduction: String
    val duplicateForToday: String
    val tempWorker: String
    val quickTempWorker: String
    val paidCashToday: String
    val showTempWorkers: String
    val overAdvanceWarn: String
    val siteBills: String
    val billsOnly: String
    val pinnedDrawings: String
    val pinAsDrawing: String
    val unpinDrawing: String
    val recycleBin: String
    val recycleBinHint: String
    val recycleBinEmpty: String
    val restoreItem: String
    val emptyBin: String
    val movedToBin: String
    val sunlightMode: String
    val pinSite: String
    val unpinSite: String
    val moveUp: String
    val moveDown: String
    val flagBroken: String
    val pinnedBadge: String
    val recycleBinDaysHint: String
    val attendanceLabel: String
    val bonusLabel: String
    val deductionLabel: String
    val pinLabel: String
    val unpinLabel: String
    val decreaseQty: String
    val increaseQty: String
    val showAmounts: String
    val hideAmounts: String
    val unitPkt: String
    val unitPcs: String
    val moreOptions: String
    val emptyBinConfirmTitle: String
    val emptyBinConfirmMsg: String
    val deleteRateConfirmTitle: String
    val siteArchivedToast: String
    val tempWorkerSaved: String
    val noActiveSitesShortcut: String
    val restoreFkError: String
    val restorePhotoMissing: String
    val tempDailyPayoutNote: String
    val workPhotoTitle: String
    val unassignedLabel: String
    val daysRunningShort: String
    val rateSaved: String
    val statusUpdated: String
    val okLabel: String
    val addRoleTagDesc: String
    val addPaidByTagDesc: String
    val splashTagline: String
    val duplicateWorkerFound: String
    val useExistingWorker: String
    val renameAsHint: String
}

object EnStrings : Strings {
    override val lang: AppLang = AppLang.EN
    override val appName: String = "Karkhana"
    override val activeSites: String = "Active Sites"
    override val presentToday: String = "Present Today"
    override val netBalance: String = "Net Balance"
    override val sites: String = "Sites"
    override val workers: String = "Workers"
    override val machines: String = "Machines"
    override val godown: String = "Godown / Store"
    override val hisab: String = "Money"
    override val info: String = "Info"
    override val settings: String = "Settings"
    override val allWorkers: String = "All Workers"
    override val allMachines: String = "All Machines"
    override val quickAction: String = "Add"
    override val addSite: String = "New Site"
    override val editSite: String = "Edit Site"
    override val addWorker: String = "Add Worker"
    override val editWorker: String = "Edit Worker"
    override val addMachine: String = "Add Machine"
    override val editMachine: String = "Edit Machine"
    override val moveMachine: String = "Move Machine"
    override val addConsumable: String = "Add Item"
    override val addPayment: String = "Add Payment"
    override val recordExpense: String = "Add Payment / Expense"
    override val markAttendance: String = "Mark Attendance"
    override val markAllPresent: String = "All Present"
    override val today: String = "Today"
    override val yesterday: String = "Yesterday"
    override val present: String = "Present"
    override val halfDay: String = "Half"
    override val absent: String = "Absent"
    override val unmarked: String = "Not Marked"
    override val statusActive: String = "Active"
    override val statusOnHold: String = "On Hold"
    override val statusCompleted: String = "Done"
    override val machineWorking: String = "Working"
    override val machineNeedsMaint: String = "Needs Service"
    override val machineUnderRepair: String = "In Repair"
    override val machineOutOfOrder: String = "Broken"
    override val siteName: String = "Site Name"
    override val location: String = "Location / Address"
    override val clientName: String = "Client Name"
    override val clientPhone: String = "Client Phone"
    override val workType: String = "Type of Work (e.g. Welding, Shed)"
    override val notes: String = "Notes"
    override val name: String = "Full Name"
    override val phone: String = "Phone Number"
    override val roleTag: String = "Worker Type / Role"
    override val dailyWage: String = "Daily Wage (₹)"
    override val effectiveFrom: String = "Rate Start Date"
    override val assignSite: String = "Which Site"
    override val unassigned: String = "No Site"
    override val machineName: String = "Machine Name"
    override val machineType: String = "Machine Type"
    override val serialTag: String = "Serial / Tag ID"
    override val machineState: String = "Machine Status"
    override val currentLocation: String = "Current Location"
    override val fromLocation: String = "From"
    override val toLocation: String = "To"
    override val transferHistory: String = "Move History"
    override val consumables: String = "Rods, Disks & Gas"
    override val added: String = "Came In"
    override val used: String = "Used"
    override val left: String = "Left"
    override val itemName: String = "Item Name"
    override val unit: String = "Unit"
    override val quantity: String = "Quantity"
    override val optionalCost: String = "Cost ₹ (Optional)"
    override val logPurchaseExpense: String = "Also count in Site Cost"
    override val returnsIncome: String = "Payment Received"
    override val wagesEarned: String = "Spent on Workers"
    override val otherExpenses: String = "Material & Machines"
    override val totalCommitted: String = "Total Site Cost"
    override val actualCashOut: String = "Cash Paid Out"
    override val workerPendingDue: String = "Still to Give Workers"
    override val cashInHand: String = "Cash in Hand"
    override val profitLoss: String = "Profit / Loss"
    override val actuallyPaid: String = "Paid to Workers"
    override val advances: String = "Advances"
    override val settlements: String = "Salary Paid"
    override val paymentType: String = "What is this for?"
    override val clientReturn: String = "Got Payment (Client)"
    override val workerAdvance: String = "Give Advance"
    override val wageSettlement: String = "Pay Salary"
    override val materialConsumable: String = "Material / Rods / Disks"
    override val transport: String = "Transport / Tempo"
    override val foodMisc: String = "Food / Other"
    override val machineRepair: String = "Machine Repair"
    override val amount: String = "Amount (₹)"
    override val date: String = "Date"
    override val paymentMode: String = "Payment Method"
    override val modeCash: String = "Cash"
    override val modeUpi: String = "UPI"
    override val modeBank: String = "Bank"
    override val modeCheque: String = "Cheque"
    override val paidToFrom: String = "Person / Shop Name"
    override val phoneUpiNumber: String = "Phone / UPI ID / Last 4"
    override val paidByTag: String = "Who Paid"
    override val refOrNote: String = "Note / Bill No."
    override val receiptPhoto: String = "Bill / Screenshot"
    override val camera: String = "Camera"
    override val gallery: String = "Gallery"
    override val removePhoto: String = "Remove"
    override val save: String = "Save"
    override val cancel: String = "Cancel"
    override val delete: String = "Delete"
    override val confirmDelete: String = "Are you sure you want to delete this?"
    override val sharePdf: String = "PDF"
    override val shareImage: String = "Image"
    override val shareSlip: String = "Send Bill / Slip"
    override val shareSiteReport: String = "Send Site Report"
    override val backupZip: String = "Save Backup (.zip)"
    override val restoreZip: String = "Restore Backup (.zip)"
    override val backupRestoreTitle: String = "Offline Backup & Restore"
    override val backupDesc: String = "Saves all records and photos into one .zip file. Keep it in Downloads, Drive, or WhatsApp."
    override val customTagsTitle: String = "Custom Tags"
    override val roleTagsLabel: String = "Worker Types"
    override val paidByTagsLabel: String = "Who Paid List"
    override val addTagHint: String = "Add new tag"
    override val language: String = "Language / भाषा"
    override val storageUsed: String = "Phone Storage"
    override val noSitesYet: String = "No sites yet. Tap + New Site to start tracking workers, machines & money."
    override val noWorkersYet: String = "No workers on this site yet. Tap + Add Worker to pick an existing worker or add a new one."
    override val noMachinesYet: String = "No machines at this location yet."
    override val noConsumablesYet: String = "No rods, disks, or gas added yet."
    override val noPaymentsYet: String = "No payments or expenses recorded yet."
    override val noTransfersYet: String = "No moves recorded yet."
    override val wageHistory: String = "Wage Change History"
    override val updateWage: String = "Change Wage"
    override val undo: String = "Undo"
    override val attendanceSaved: String = "Attendance saved"
    override val backupSuccess: String = "Backup saved successfully"
    override val restoreSuccess: String = "Backup restored! Data reloaded."
    override val backupFailed: String = "Backup failed"
    override val restoreFailed: String = "Invalid or corrupted backup file"
    override val searchHint: String = "Search..."
    override val searchAllHint: String = "Search sites, workers, machines, photos..."
    override val allFilter: String = "All"
    override val workerDaysSummary: String = "Days"
    override val pendingLabel: String = "Due"
    override val balanceDue: String = "Still to Give"
    override val siteDetails: String = "Site Details"
    override val changeStatus: String = "Site Status"
    override val photo: String = "Photo"
    override val close: String = "Close"
    override val siteFallback: String = "Site"
    override val perDay: String = "/day"
    override val allTime: String = "All-Time"
    override val notFound: String = "Not found"
    override val noMatchingResults: String = "No matching results found."
    override val clearFilter: String = "Clear Filter"
    override val confirmRestore: String = "Restoring a backup will REPLACE all current sites, workers, attendance, payments, and photos. Continue?"
    override val confirmDeleteSiteWarn: String = "Deleting this site moves machines to Godown, unassigns workers, and removes its records."
    override val confirmDeleteWorkerWarn: String = "Deleting this worker permanently removes their wage history and attendance. Past payments stay on the site."
    override val cantDeleteSiteHasHistory: String = "Cannot delete a site with attendance or payment history. Use Archive Site instead."
    override val deletePaymentLinkedWarn: String = "This payment is linked to a material purchase. Deleting it keeps stock quantity unchanged."
    override val shareError: String = "Could not share report. Please check storage and try again."
    override val invalidDate: String = "Use DD/MM/YYYY picker or YYYY-MM-DD"
    override val invalidAmount: String = "Enter an amount more than 0"
    override val invalidQty: String = "Enter a quantity more than 0"
    override val costNeedsQty: String = "Enter a quantity more than 0 to add cost"
    override val pickWorkerHint: String = "Select a worker first"
    override val noWorkersHint: String = "Add a worker first to record an advance or salary payment."
    override val back: String = "Back"
    override val prev: String = "Previous"
    override val next: String = "Next"
    override val remove: String = "Remove"
    override val start: String = "Start"
    override val editPayment: String = "Edit Payment"
    override val lastBackup: String = "Last backup"
    override val databaseLabel: String = "Database"
    override val photosLabel: String = "Photos"
    override val saving: String = "Saving..."
    override val insufficientStock: String = "Exceeds current stock left"
    override val futureDateWarn: String = "Cannot mark future dates"
    override val unsavedChanges: String = "Discard unsaved changes?"
    override val deleteTagConfirm: String = "Remove this tag from quick list?"
    override val backupCreatedShare: String = "Backup file created. Choose where to save or share it."
    override val weekdayHeaders: List<String> = listOf("M", "T", "W", "T", "F", "S", "S")
    override val presentShort: String = "P"
    override val halfShort: String = "½"
    override val absentShort: String = "A"
    override val onlyOneLocation: String = "Add another site to move this machine."
    override val clearSearch: String = "Clear"
    override val selectDate: String = "Pick Date"
    override val restore: String = "Restore"
    override val discard: String = "Discard"
    override val keepEditing: String = "Keep Editing"
    override val loading: String = "Loading..."
    override val toggleLangDesc: String = "Switch language to Hindi"
    override val offlineBadge: String = "100% Offline"
    override val actionFailed: String = "Could not complete this action. Please check storage and try again."
    override val partyShopName: String = "Shop / Supplier Name"
    override val pickExistingWorker: String = "Add Existing Worker"
    override val createNewWorker: String = "Create New Worker"
    override val moveHere: String = "Move Here"
    override val addToSite: String = "Add to Site"
    override val noOtherWorkers: String = "All workers are already on this site. Create a new worker above."
    override val futureAttendanceBlocked: String = "You cannot mark attendance for future dates."
    override val themeTitle: String = "Theme / Display"
    override val themeLight: String = "Light"
    override val themeDark: String = "Dark"
    override val themeSystem: String = "System"
    override val toggleThemeDesc: String = "Change theme mode"
    override val spentOnWorkers: String = "Spent on Workers"
    override val spentOnMaterialMachines: String = "Material, Machines & Other"
    override val totalSiteCost: String = "Total Site Cost"
    override val paymentReceived: String = "Payment Received"
    override val paidLabel: String = "Paid"
    override val stillToGive: String = "Still to give"
    override val photoSaved: String = "Photo attached ✓"
    override val moveShort: String = "Move"
    override val presentPill: String = "Present"
    override val halfPill: String = "Half"
    override val absentPill: String = "Absent"
    override val markedAt: String = "Marked at"
    override val viewSite: String = "Open Site"
    override val addedToSite: String = "added to"
    override val overallTab: String = "Overall"
    override val overallMoneyTitle: String = "All Sites Total"
    override val bySiteBreakdown: String = "Profit / Loss by Site"
    override val startedLabel: String = "Started"
    override val dayOne: String = "Started today"
    override val daysRunningSuffix: String = "days running"
    override val workPhotos: String = "Work Photos"
    override val addWorkPhoto: String = "Add Work Photo"
    override val noPhotosYet: String = "No work photos yet. Tap + Add Work Photo to save site progress."
    override val captionOptional: String = "Note / Caption (optional)"
    override val statusArchived: String = "Archived"
    override val archiveSite: String = "Archive Site"
    override val restoreSite: String = "Restore Site"
    override val archivedSites: String = "Archived"
    override val siteArchivedMsg: String = "Site archived safely (books kept)"
    override val siteRestoredMsg: String = "Site restored to Active"
    override val rateCardTitle: String = "Consumable Rate Card"
    override val rateCardHint: String = "Default rate per unit auto-fills cost when adding stock."
    override val defaultRateLabel: String = "Rate (₹)"
    override val addRateItem: String = "Save Rate"
    override val autoRateApplied: String = "Auto-filled from rate card"
    override val edit: String = "Edit"
    override val privacyHiddenHint: String = "Amounts hidden • Double-tap to show"
    override val doubleTapToHide: String = "Double-tap to hide amounts"
    override val holdToRepeatHint: String = "Hold − / + to count fast"
    override val workerBonus: String = "Add Bonus"
    override val workerDeduction: String = "Deduction"
    override val duplicateForToday: String = "Duplicate for Today"
    override val tempWorker: String = "Temp / Badli"
    override val quickTempWorker: String = "Quick Temp"
    override val paidCashToday: String = "Paid cash today"
    override val showTempWorkers: String = "Temp"
    override val overAdvanceWarn: String = "Extra paid — worker owes"
    override val siteBills: String = "Site Bills"
    override val billsOnly: String = "Bills Only"
    override val pinnedDrawings: String = "Pinned Drawings"
    override val pinAsDrawing: String = "Pin as Drawing"
    override val unpinDrawing: String = "Unpin"
    override val recycleBin: String = "Recycle Bin"
    override val recycleBinHint: String = "Deleted payments & photos stay recoverable for 30 days."
    override val recycleBinEmpty: String = "Recycle bin is empty."
    override val restoreItem: String = "Restore"
    override val emptyBin: String = "Empty Bin"
    override val movedToBin: String = "Moved to Recycle Bin (30 days)"
    override val sunlightMode: String = "Sunlight"
    override val pinSite: String = "Pin to Top"
    override val unpinSite: String = "Unpin Site"
    override val moveUp: String = "Move Up"
    override val moveDown: String = "Move Down"
    override val flagBroken: String = "Mark as Broken"
    override val pinnedBadge: String = "Pinned"
    override val recycleBinDaysHint: String = "30 days"
    override val attendanceLabel: String = "Attendance"
    override val bonusLabel: String = "Bonus"
    override val deductionLabel: String = "Deduction"
    override val pinLabel: String = "Pin"
    override val unpinLabel: String = "Unpin"
    override val decreaseQty: String = "Decrease quantity"
    override val increaseQty: String = "Increase quantity"
    override val showAmounts: String = "Show amounts"
    override val hideAmounts: String = "Hide amounts"
    override val unitPkt: String = "pkt"
    override val unitPcs: String = "pcs"
    override val moreOptions: String = "More options"
    override val emptyBinConfirmTitle: String = "Empty Recycle Bin?"
    override val emptyBinConfirmMsg: String = "All deleted payments and photos in the Recycle Bin will be permanently removed and cannot be recovered."
    override val deleteRateConfirmTitle: String = "Remove rate item?"
    override val siteArchivedToast: String = "Site archived"
    override val tempWorkerSaved: String = "Temp worker added for today"
    override val noActiveSitesShortcut: String = "No active site yet. Create a site first."
    override val restoreFkError: String = "Cannot restore because its site or worker was deleted."
    override val restorePhotoMissing: String = "Cannot restore because the photo file is no longer on this phone."
    override val tempDailyPayoutNote: String = "Temp / Badli daily payout"
    override val workPhotoTitle: String = "Work Photo"
    override val unassignedLabel: String = "Unassigned"
    override val daysRunningShort: String = "d"
    override val rateSaved: String = "Rate saved"
    override val statusUpdated: String = "Status updated"
    override val okLabel: String = "OK"
    override val addRoleTagDesc: String = "Add worker type tag"
    override val addPaidByTagDesc: String = "Add who paid tag"
    override val splashTagline: String = "SITE • WORKERS • HISAB"
    override val duplicateWorkerFound: String = "Same name already exists"
    override val useExistingWorker: String = "Use Existing"
    override val renameAsHint: String = "Rename as"
}

object HiStrings : Strings {
    override val lang: AppLang = AppLang.HI
    override val appName: String = "कारखाना"
    override val activeSites: String = "चालू साइट"
    override val presentToday: String = "आज हाज़िर"
    override val netBalance: String = "कुल बैलेंस"
    override val sites: String = "साइट"
    override val workers: String = "वर्कर"
    override val machines: String = "मशीनें"
    override val godown: String = "गोदाम / स्टोर"
    override val hisab: String = "हिसाब"
    override val info: String = "जानकारी"
    override val settings: String = "सेटिंग्स"
    override val allWorkers: String = "सभी वर्कर"
    override val allMachines: String = "सभी मशीनें"
    override val quickAction: String = "जोड़ें"
    override val addSite: String = "नई साइट"
    override val editSite: String = "साइट बदलें"
    override val addWorker: String = "वर्कर जोड़ें"
    override val editWorker: String = "वर्कर बदलें"
    override val addMachine: String = "मशीन जोड़ें"
    override val editMachine: String = "मशीन बदलें"
    override val moveMachine: String = "मशीन भेजें"
    override val addConsumable: String = "सामान जोड़ें"
    override val addPayment: String = "पेमेंट जोड़ें"
    override val recordExpense: String = "पेमेंट / खर्चा लिखें"
    override val markAttendance: String = "हाज़िरी लगाएँ"
    override val markAllPresent: String = "सब हाज़िर"
    override val today: String = "आज"
    override val yesterday: String = "बीता कल"
    override val present: String = "हाज़िर"
    override val halfDay: String = "आधा"
    override val absent: String = "छुट्टी"
    override val unmarked: String = "बाकी"
    override val statusActive: String = "चालू"
    override val statusOnHold: String = "रुका"
    override val statusCompleted: String = "पूरा"
    override val machineWorking: String = "चालू"
    override val machineNeedsMaint: String = "सर्विस चाहिए"
    override val machineUnderRepair: String = "रिपेयर में"
    override val machineOutOfOrder: String = "खराब"
    override val siteName: String = "साइट का नाम"
    override val location: String = "पता / लोकेशन"
    override val clientName: String = "क्लाइंट का नाम"
    override val clientPhone: String = "क्लाइंट मोबाइल नंबर"
    override val workType: String = "काम का प्रकार (वेल्डिंग, शेड)"
    override val notes: String = "नोट"
    override val name: String = "पूरा नाम"
    override val phone: String = "मोबाइल नंबर"
    override val roleTag: String = "वर्कर टाइप / रोल"
    override val dailyWage: String = "दिहाड़ी (₹)"
    override val effectiveFrom: String = "रेट शुरू तारीख"
    override val assignSite: String = "कौन सी साइट"
    override val unassigned: String = "किसी साइट पर नहीं"
    override val machineName: String = "मशीन का नाम"
    override val machineType: String = "मशीन का प्रकार"
    override val serialTag: String = "सीरियल / टैग नं."
    override val machineState: String = "मशीन कैसी है"
    override val currentLocation: String = "अभी कहाँ है"
    override val fromLocation: String = "कहाँ से"
    override val toLocation: String = "कहाँ गया"
    override val transferHistory: String = "आने-जाने का रिकॉर्ड"
    override val consumables: String = "रॉड, डिस्क और गैस"
    override val added: String = "आया"
    override val used: String = "खर्च"
    override val left: String = "बचा"
    override val itemName: String = "सामान का नाम"
    override val unit: String = "इकाई"
    override val quantity: String = "मात्रा"
    override val optionalCost: String = "खर्च ₹ (ज़रूरी नहीं)"
    override val logPurchaseExpense: String = "साइट खर्च में भी जोड़ें"
    override val returnsIncome: String = "मिला पेमेंट"
    override val wagesEarned: String = "वर्कर पर खर्च"
    override val otherExpenses: String = "सामान व मशीन खर्च"
    override val totalCommitted: String = "साइट का कुल खर्च"
    override val actualCashOut: String = "असल नकद दिया"
    override val workerPendingDue: String = "वर्कर को देना बाकी"
    override val cashInHand: String = "हाथ में नकद"
    override val profitLoss: String = "फायदा / नुकसान"
    override val actuallyPaid: String = "दिया गया"
    override val advances: String = "एडवांस"
    override val settlements: String = "पगार दी"
    override val paymentType: String = "यह किस लिए है?"
    override val clientReturn: String = "क्लाइंट से पैसा मिला"
    override val workerAdvance: String = "एडवांस देना"
    override val wageSettlement: String = "पगार देना"
    override val materialConsumable: String = "सामान / रॉड / डिस्क"
    override val transport: String = "गाड़ी / भाड़ा"
    override val foodMisc: String = "खाना / अन्य"
    override val machineRepair: String = "मशीन रिपेयर"
    override val amount: String = "रकम (₹)"
    override val date: String = "तारीख"
    override val paymentMode: String = "पेमेंट तरीका"
    override val modeCash: String = "नकद"
    override val modeUpi: String = "UPI"
    override val modeBank: String = "बैंक"
    override val modeCheque: String = "चेक"
    override val paidToFrom: String = "व्यक्ति / दुकान का नाम"
    override val phoneUpiNumber: String = "मोबाइल / UPI नं. / आखिरी 4"
    override val paidByTag: String = "किसने दिया"
    override val refOrNote: String = "नोट / बिल नं."
    override val receiptPhoto: String = "बिल / स्क्रीनशॉट"
    override val camera: String = "कैमरा"
    override val gallery: String = "गैलरी"
    override val removePhoto: String = "हटाएँ"
    override val save: String = "सेव करें"
    override val cancel: String = "रद्द करें"
    override val delete: String = "हटाएँ"
    override val confirmDelete: String = "क्या आप वाकई इसे हटाना चाहते हैं?"
    override val sharePdf: String = "PDF"
    override val shareImage: String = "फ़ोटो"
    override val shareSlip: String = "हिसाब पर्ची भेजें"
    override val shareSiteReport: String = "साइट रिपोर्ट भेजें"
    override val backupZip: String = "बैकअप सेव करें (.zip)"
    override val restoreZip: String = "बैकअप वापस लाएँ (.zip)"
    override val backupRestoreTitle: String = "ऑफ़लाइन बैकअप और रीस्टोर"
    override val backupDesc: String = "सारा डेटा और फ़ोटो एक .zip फ़ाइल में सेव होते हैं। इसे फ़ोन, ड्राइव या WhatsApp पर रखें।"
    override val customTagsTitle: String = "अपने टैग जोड़ें"
    override val roleTagsLabel: String = "वर्कर के प्रकार"
    override val paidByTagsLabel: String = "किसने दिया लिस्ट"
    override val addTagHint: String = "नया टैग लिखें"
    override val language: String = "Language / भाषा"
    override val storageUsed: String = "फ़ोन स्टोरेज"
    override val noSitesYet: String = "अभी कोई साइट नहीं है। शुरू करने के लिए + नई साइट दबाएँ।"
    override val noWorkersYet: String = "इस साइट पर अभी कोई वर्कर नहीं है। + वर्कर जोड़ें दबाकर पुराने या नए वर्कर चुनें।"
    override val noMachinesYet: String = "यहाँ अभी कोई मशीन नहीं है।"
    override val noConsumablesYet: String = "अभी कोई रॉड, डिस्क या गैस दर्ज नहीं है।"
    override val noPaymentsYet: String = "अभी कोई पेमेंट या खर्चा दर्ज नहीं है।"
    override val noTransfersYet: String = "अभी कोई मशीन ट्रांसफ़र दर्ज नहीं है।"
    override val wageHistory: String = "दिहाड़ी बदलने का इतिहास"
    override val updateWage: String = "दिहाड़ी बदलें"
    override val undo: String = "वापस लें"
    override val attendanceSaved: String = "हाज़िरी सेव हो गई"
    override val backupSuccess: String = "बैकअप सेव हो गया"
    override val restoreSuccess: String = "बैकअप वापस आ गया! डेटा रीलोड हो गया।"
    override val backupFailed: String = "बैकअप नहीं हो पाया"
    override val restoreFailed: String = "बैकअप फ़ाइल सही नहीं है"
    override val searchHint: String = "खोजें..."
    override val searchAllHint: String = "साइट, वर्कर, मशीन, फ़ोटो खोजें..."
    override val allFilter: String = "सभी"
    override val workerDaysSummary: String = "दिन"
    override val pendingLabel: String = "बाकी"
    override val balanceDue: String = "देना बाकी"
    override val siteDetails: String = "साइट विवरण"
    override val changeStatus: String = "साइट स्थिति"
    override val photo: String = "फ़ोटो"
    override val close: String = "बंद करें"
    override val siteFallback: String = "साइट"
    override val perDay: String = "/दिन"
    override val allTime: String = "कुल (अब तक)"
    override val notFound: String = "नहीं मिला"
    override val noMatchingResults: String = "कोई मिलता-जुलता परिणाम नहीं मिला।"
    override val clearFilter: String = "फ़िल्टर हटाएँ"
    override val confirmRestore: String = "बैकअप वापस लाने से अभी का सारा डेटा (साइट, वर्कर, हाज़िरी, पेमेंट, फ़ोटो) बदल जाएगा। क्या आगे बढ़ें?"
    override val confirmDeleteSiteWarn: String = "इस साइट को हटाने पर मशीनें गोदाम जाएँगी, वर्कर बिना साइट हो जाएँगे, और इस साइट का रिकॉर्ड हट जाएगा।"
    override val confirmDeleteWorkerWarn: String = "इस वर्कर को हटाने से उनकी दिहाड़ी इतिहास और हाज़िरी हमेशा के लिए हट जाएगी। पुराने पेमेंट साइट हिसाब में रह जाएँगे।"
    override val cantDeleteSiteHasHistory: String = "जिस साइट में हाज़िरी या पेमेंट रिकॉर्ड है उसे हटाया नहीं जा सकता। इसके बजाय 'साइट आर्काइव करें' चुनें।"
    override val deletePaymentLinkedWarn: String = "यह पेमेंट सामान खरीद से जुड़ा है। इसे हटाने से स्टॉक की मात्रा नहीं बदलेगी।"
    override val shareError: String = "रिपोर्ट शेयर नहीं हो सकी। स्टोरेज जांचकर दोबारा कोशिश करें।"
    override val invalidDate: String = "DD/MM/YYYY पिकर या YYYY-MM-DD चुनें"
    override val invalidAmount: String = "सही रकम लिखें (0 से ज़्यादा)"
    override val invalidQty: String = "सही मात्रा लिखें (0 से ज़्यादा)"
    override val costNeedsQty: String = "खर्च लिखने के लिए 0 से ज़्यादा मात्रा डालें"
    override val pickWorkerHint: String = "पहले एक वर्कर चुनें"
    override val noWorkersHint: String = "एडवांस या पगार देने के लिए पहले वर्कर जोड़ें।"
    override val back: String = "पीछे"
    override val prev: String = "पिछला"
    override val next: String = "अगला"
    override val remove: String = "हटाएँ"
    override val start: String = "शुरुआत"
    override val editPayment: String = "पेमेंट बदलें"
    override val lastBackup: String = "आख़िरी बैकअप"
    override val databaseLabel: String = "डेटाबेस"
    override val photosLabel: String = "फ़ोटो"
    override val saving: String = "सेव हो रहा है..."
    override val insufficientStock: String = "चेतावनी: यह बचे स्टॉक से ज़्यादा है"
    override val futureDateWarn: String = "आने वाली तारीख़ पर हाज़िरी नहीं लग सकती"
    override val unsavedChanges: String = "बिना सेव किए बंद करें?"
    override val deleteTagConfirm: String = "क्या इस टैग को लिस्ट से हटाएँ?"
    override val backupCreatedShare: String = "बैकअप फ़ाइल बन गई है। सेव या शेयर करने की जगह चुनें।"
    override val weekdayHeaders: List<String> = listOf("सो", "मं", "बु", "गु", "शु", "श", "र")
    override val presentShort: String = "हा"
    override val halfShort: String = "½"
    override val absentShort: String = "छु"
    override val onlyOneLocation: String = "मशीन भेजने के लिए एक और साइट जोड़ें।"
    override val clearSearch: String = "साफ़ करें"
    override val selectDate: String = "तारीख चुनें"
    override val restore: String = "वापस लाएँ"
    override val discard: String = "हटाएँ"
    override val keepEditing: String = "जारी रखें"
    override val loading: String = "लोड हो रहा है..."
    override val toggleLangDesc: String = "भाषा अंग्रेज़ी में बदलें"
    override val offlineBadge: String = "100% ऑफ़लाइन"
    override val actionFailed: String = "यह काम पूरा नहीं हो सका। स्टोरेज जांचकर दोबारा कोशिश करें।"
    override val partyShopName: String = "दुकान / सप्लायर का नाम"
    override val pickExistingWorker: String = "पुराने वर्कर चुनें"
    override val createNewWorker: String = "नया वर्कर बनाएँ"
    override val moveHere: String = "यहाँ लाएँ"
    override val addToSite: String = "साइट पर जोड़ें"
    override val noOtherWorkers: String = "सभी वर्कर पहले से इस साइट पर हैं। ऊपर से नया वर्कर बनाएँ।"
    override val futureAttendanceBlocked: String = "आने वाली तारीख़ की हाज़िरी नहीं लगाई जा सकती।"
    override val themeTitle: String = "थीम / डिस्प्ले"
    override val themeLight: String = "लाइट"
    override val themeDark: String = "डार्क"
    override val themeSystem: String = "सिस्टम"
    override val toggleThemeDesc: String = "थीम मोड बदलें"
    override val spentOnWorkers: String = "वर्कर पर खर्च"
    override val spentOnMaterialMachines: String = "सामान, मशीन व अन्य खर्च"
    override val totalSiteCost: String = "साइट का कुल खर्च"
    override val paymentReceived: String = "मिला पेमेंट"
    override val paidLabel: String = "दिया"
    override val stillToGive: String = "देना बाकी"
    override val photoSaved: String = "फ़ोटो जुड़ गई ✓"
    override val moveShort: String = "भेजें"
    override val presentPill: String = "हाज़िर"
    override val halfPill: String = "आधा"
    override val absentPill: String = "छुट्टी"
    override val markedAt: String = "हाज़िरी लगी:"
    override val viewSite: String = "साइट खोलें"
    override val addedToSite: String = "जुड़ गए:"
    override val overallTab: String = "कुल हिसाब"
    override val overallMoneyTitle: String = "सभी साइट का कुल हिसाब"
    override val bySiteBreakdown: String = "हर साइट का फायदा / नुकसान"
    override val startedLabel: String = "शुरू हुआ"
    override val dayOne: String = "आज शुरू हुआ"
    override val daysRunningSuffix: String = "दिन से चालू"
    override val workPhotos: String = "काम की फ़ोटो"
    override val addWorkPhoto: String = "काम की फ़ोटो जोड़ें"
    override val noPhotosYet: String = "अभी कोई काम की फ़ोटो नहीं है। + काम की फ़ोटो जोड़ें दबाकर साइट की प्रोग्रेस सेव करें।"
    override val captionOptional: String = "नोट / विवरण (ज़रूरी नहीं)"
    override val statusArchived: String = "आर्काइव"
    override val archiveSite: String = "साइट आर्काइव करें"
    override val restoreSite: String = "साइट वापस लाएँ"
    override val archivedSites: String = "आर्काइव साइट"
    override val siteArchivedMsg: String = "साइट सुरक्षित रूप से आर्काइव हो गई (हिसाब सुरक्षित)"
    override val siteRestoredMsg: String = "साइट फिर से चालू कर दी गई"
    override val rateCardTitle: String = "सामग्री दर सूची (रेट कार्ड)"
    override val rateCardHint: String = "स्टॉक जोड़ते समय तय दर से खर्च अपने-आप भर जाएगा।"
    override val defaultRateLabel: String = "दर (₹)"
    override val addRateItem: String = "दर सेव करें"
    override val autoRateApplied: String = "रेट कार्ड से अपने-आप भरा गया"
    override val edit: String = "बदलें"
    override val privacyHiddenHint: String = "रकम छिपी है • दिखाने के लिए डबल-टैप करें"
    override val doubleTapToHide: String = "रकम छिपाने के लिए डबल-टैप करें"
    override val holdToRepeatHint: String = "तेज़ गिनती के लिए − / + दबाए रखें"
    override val workerBonus: String = "बोनस जोड़ें"
    override val workerDeduction: String = "कटौती"
    override val duplicateForToday: String = "आज के लिए कॉपी करें"
    override val tempWorker: String = "अस्थायी / बदली"
    override val quickTempWorker: String = "बदली वर्कर"
    override val paidCashToday: String = "आज नकद भुगतान किया"
    override val showTempWorkers: String = "बदली"
    override val overAdvanceWarn: String = "ज़्यादा भुगतान — वर्कर पर बकाया"
    override val siteBills: String = "साइट के बिल"
    override val billsOnly: String = "सिर्फ़ बिल"
    override val pinnedDrawings: String = "पिन की गई ड्राइंग"
    override val pinAsDrawing: String = "ड्राइंग पिन करें"
    override val unpinDrawing: String = "पिन हटाएँ"
    override val recycleBin: String = "रीसाइकल बिन"
    override val recycleBinHint: String = "डिलीट किए गए पेमेंट और फ़ोटो 30 दिन तक वापस मिल सकते हैं।"
    override val recycleBinEmpty: String = "रीसाइकल बिन खाली है।"
    override val restoreItem: String = "वापस लाएँ"
    override val emptyBin: String = "बिन खाली करें"
    override val movedToBin: String = "रीसाइकल बिन में भेजा गया (30 दिन)"
    override val sunlightMode: String = "धूप मोड"
    override val pinSite: String = "ऊपर पिन करें"
    override val unpinSite: String = "पिन हटाएँ"
    override val moveUp: String = "ऊपर ले जाएँ"
    override val moveDown: String = "नीचे ले जाएँ"
    override val flagBroken: String = "खराब दर्ज करें"
    override val pinnedBadge: String = "पिन किया"
    override val recycleBinDaysHint: String = "30 दिन"
    override val attendanceLabel: String = "हाज़िरी"
    override val bonusLabel: String = "बोनस"
    override val deductionLabel: String = "कटौती"
    override val pinLabel: String = "पिन करें"
    override val unpinLabel: String = "पिन हटाएँ"
    override val decreaseQty: String = "मात्रा घटाएँ"
    override val increaseQty: String = "मात्रा बढ़ाएँ"
    override val showAmounts: String = "रकम दिखाएँ"
    override val hideAmounts: String = "रकम छिपाएँ"
    override val unitPkt: String = "पैकेट"
    override val unitPcs: String = "पीस"
    override val moreOptions: String = "और विकल्प"
    override val emptyBinConfirmTitle: String = "रीसाइकल बिन खाली करें?"
    override val emptyBinConfirmMsg: String = "रीसाइकल बिन की सभी चीज़ें हमेशा के लिए हट जाएँगी और वापस नहीं मिल सकेंगी।"
    override val deleteRateConfirmTitle: String = "दर आइटम हटाएँ?"
    override val siteArchivedToast: String = "साइट आर्काइव हो गई"
    override val tempWorkerSaved: String = "आज के लिए बदली वर्कर जुड़ गए"
    override val noActiveSitesShortcut: String = "अभी कोई चालू साइट नहीं है। पहले साइट बनाएँ।"
    override val restoreFkError: String = "वापस नहीं लाया जा सकता क्योंकि इसकी साइट या वर्कर हटाया जा चुका है।"
    override val restorePhotoMissing: String = "वापस नहीं लाया जा सकता क्योंकि फ़ोटो फ़ाइल अब फ़ोन में नहीं है।"
    override val tempDailyPayoutNote: String = "बदली वर्कर की दैनिक मज़दूरी"
    override val workPhotoTitle: String = "काम की फ़ोटो"
    override val unassignedLabel: String = "बिना साइट"
    override val daysRunningShort: String = " दिन"
    override val rateSaved: String = "दर सेव हो गई"
    override val statusUpdated: String = "स्थिति बदल गई"
    override val okLabel: String = "ठीक है"
    override val addRoleTagDesc: String = "वर्कर प्रकार टैग जोड़ें"
    override val addPaidByTagDesc: String = "किसने दिया टैग जोड़ें"
    override val splashTagline: String = "साइट • वर्कर • हिसाब"
    override val duplicateWorkerFound: String = "इसी नाम के वर्कर पहले से मौजूद हैं"
    override val useExistingWorker: String = "पुराना चुनें"
    override val renameAsHint: String = "नाम बदलें"
}

fun stringsFor(lang: AppLang): Strings = if (lang == AppLang.HI) HiStrings else EnStrings

val LocalStrings = staticCompositionLocalOf<Strings> { EnStrings }
