import 'package:flutter/widgets.dart';

import '../../core/work_order_state_machine.dart';
import '../../l10n/gen/app_localizations.dart';

extension L10nX on BuildContext {
  AppLocalizations get l10n => AppLocalizations.of(this);

  bool get isArabic => Localizations.localeOf(this).languageCode == 'ar';
}

/// Libellés des valeurs d'énumération de l'API (mêmes termes que le web).
extension EnumLabels on AppLocalizations {
  String workOrderStatus(String status) => switch (status) {
    'NEW' => statusNew,
    'PLANNED' => statusPlanned,
    'IN_PROGRESS' => statusInProgress,
    'WAITING_PARTS' => statusWaitingParts,
    'DONE' => statusDone,
    'CLOSED' => statusClosed,
    'CANCELLED' => statusCancelled,
    _ => status,
  };

  String workOrderType(String type) => switch (type) {
    'CORRECTIVE' => typeCorrective,
    'PREVENTIVE' => typePreventive,
    'IMPROVEMENT' => typeImprovement,
    'INSPECTION' => typeInspection,
    _ => type,
  };

  String priority(String priority) => switch (priority) {
    'CRITICAL' => priorityCritical,
    'HIGH' => priorityHigh,
    'MEDIUM' => priorityMedium,
    'LOW' => priorityLow,
    _ => priority,
  };

  String equipmentStatus(String status) => switch (status) {
    'RUNNING' => equipmentRunning,
    'DOWN' => equipmentDown,
    'UNDER_MAINTENANCE' => equipmentUnderMaintenance,
    'OUT_OF_SERVICE' => equipmentOutOfService,
    _ => status,
  };

  String criticalityLabel(String? criticality) => switch (criticality) {
    'A' => criticalityA,
    'B' => criticalityB,
    'C' => criticalityC,
    _ => '',
  };

  String historyKind(String kind) => switch (kind) {
    'WORK_REQUEST' => historyWorkRequest,
    'WORK_ORDER' => historyWorkOrder,
    'PART_CONSUMPTION' => historyPart,
    _ => kind,
  };

  String operationType(String type) => switch (type) {
    'METER_READING_CREATE' => opMeterReading,
    'WORK_ORDER_TRANSITION' => opTransition,
    'WORK_ORDER_REPORT' => opReport,
    'LABOR_ADD' => opLabor,
    'ATTACHMENT_UPLOAD' || 'TASK_PHOTO' || 'WORK_REQUEST_PHOTO' => opPhoto,
    'TASK_UPDATE' => opTask,
    'LOCKOUT_STEP' || 'LOCKOUT_COMPLETE' => opLockout,
    'STOCK_ISSUE' => opStockIssue,
    'STOCK_RETURN' => opStockReturn,
    'WORK_REQUEST_CREATE' => opWorkRequest,
    _ => type,
  };

  /// Message d'une erreur de l'API ou du réseau.
  String errorMessage(String code) => switch (code) {
    'NETWORK' => errorNetwork,
    'SESSION_EXPIRED' => sessionExpired,
    'INVALID_CREDENTIALS' => errorInvalidCredentials,
    'ACCOUNT_LOCKED' => errorAccountLocked,
    'ACCESS_DENIED' => errorAccessDenied,
    'RESOURCE_NOT_FOUND' => errorNotFound,
    'CONCURRENT_MODIFICATION' => errorConcurrent,
    'METER_READING_DECREASING' => errorMeterDecreasing,
    'INSUFFICIENT_STOCK' => errorInsufficientStock,
    'INVALID_TRANSITION' => errorInvalidTransition,
    'VALIDATION_FAILED' => errorValidation,
    'LOCKOUT_REQUIRED' || 'LOCKOUT_INCOMPLETE' => errorLockout,
    'TRANSITION_PRECONDITION_FAILED' || 'REPORT_INCOMPLETE' || 'TASKS_INCOMPLETE' || 'LABOR_RUNNING' ||
    'LABOR_REQUIRED' || 'RESTART_TIME_REQUIRED' => errorPrecondition,
    'WORK_ORDER_NOT_EDITABLE' || 'WORK_ORDER_NOT_OPEN' || 'TASK_NOT_EDITABLE' => errorNotEditable,
    'RETURN_EXCEEDS_ISSUED' => errorReturnExceeds,
    'INVALID_TIME_RANGE' => errorInvalidTime,
    'LOCAL_FILE_MISSING' => errorFileMissing,
    'REMOVED_FROM_WORK_ORDER' => errorRemovedFromWorkOrder,
    _ => errorGeneric(code),
  };

  /// Ce qui manque pour une transition (liste affichée au technicien).
  String precondition(TransitionPrecondition p) => switch (p) {
    TransitionPrecondition.lockoutRequired => preLockout,
    TransitionPrecondition.reportIncomplete => preReport,
    TransitionPrecondition.tasksIncomplete => preTasks,
    TransitionPrecondition.laborRunning => preLaborRunning,
    TransitionPrecondition.laborRequired => preLaborRequired,
    TransitionPrecondition.restartTimeRequired => preRestart,
  };

  String attachmentKind(String kind) => switch (kind) {
    'PHOTO_BEFORE' => kindPhotoBefore,
    'PHOTO_AFTER' => kindPhotoAfter,
    'SIGNATURE' => kindSignature,
    'LOTO_PROOF' => kindLotoProof,
    'TASK_PHOTO' => kindTaskPhoto,
    _ => kind,
  };

  /// Libellé du bouton d'une transition du technicien.
  String transitionAction(String from, String to) => switch (to) {
    'IN_PROGRESS' => from == 'WAITING_PARTS' ? actionResume : actionStart,
    'WAITING_PARTS' => actionWaitingParts,
    'DONE' => actionDone,
    _ => workOrderStatus(to),
  };
}
