// ignore: unused_import
import 'package:intl/intl.dart' as intl;

import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Arabic (`ar`).
class AppLocalizationsAr extends AppLocalizations {
  AppLocalizationsAr([String locale = 'ar']) : super(locale);

  @override
  String get appTitle => 'طبيب الماكينة';

  @override
  String get slogan => 'طبيب الماكينة، تا بلا ريزو';

  @override
  String get loginTitle => 'دخول التقني';

  @override
  String get email => 'البريد الإلكتروني';

  @override
  String get password => 'كلمة المرور';

  @override
  String get showPassword => 'إظهار كلمة المرور';

  @override
  String get hidePassword => 'إخفاء كلمة المرور';

  @override
  String get signIn => 'دخول';

  @override
  String get fieldRequired => 'حقل إلزامي';

  @override
  String get invalidNumber => 'رقم غير صالح';

  @override
  String get sessionExpired =>
      'انتهت صلاحية الجلسة. سجّل الدخول من جديد لاستئناف المزامنة.';

  @override
  String sessionExpiredWithPending(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'ستُرسَل الإدخالات المعلّقة ($count)',
      one: 'سيُرسَل الإدخال المعلّق',
    );
    return 'انتهت صلاحية الجلسة. سجّل الدخول من جديد: $_temp0 بعد ذلك، ولن يضيع شيء.';
  }

  @override
  String get errorInvalidCredentials =>
      'البريد الإلكتروني أو كلمة المرور غير صحيحة.';

  @override
  String get errorAccountLocked =>
      'الحساب مقفل بعد عدة محاولات فاشلة. أعد المحاولة بعد 15 دقيقة.';

  @override
  String get errorNetwork => 'لا اتصال بالخادم. تحقّق من الشبكة.';

  @override
  String get errorAccessDenied => 'إجراء غير مسموح به لحسابك.';

  @override
  String get errorNotFound => 'العنصر غير موجود على الخادم.';

  @override
  String get errorConcurrent => 'عُدّل في الأثناء من طرف شخص آخر.';

  @override
  String get errorMeterDecreasing => 'القيمة أقل من آخر قراءة للعداد.';

  @override
  String get errorInsufficientStock =>
      'المخزون غير كافٍ: تم إبلاغ أمين المخزن.';

  @override
  String get errorInvalidTransition =>
      'تغيير الحالة غير ممكن من الحالة الحالية.';

  @override
  String get errorValidation => 'رفض الخادم البيانات.';

  @override
  String get errorNotTechnician => 'هذا التطبيق مخصص لتقنيي الصيانة.';

  @override
  String errorOtherOwner(int count, String name) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count إدخالات لم تُرسَل بعد',
      one: 'إدخال لم يُرسَل بعد',
    );
    return 'يحتوي هذا الهاتف على $_temp0 للتقني $name. اطلب من $name تسجيل الدخول من جديد للمزامنة، ثم أعد المحاولة.';
  }

  @override
  String errorGeneric(String code) {
    return 'خطأ: $code';
  }

  @override
  String get myWorkOrders => 'أوامر عملي اليوم';

  @override
  String get sectionToday => 'اليوم';

  @override
  String get sectionUpcoming => 'القادمة';

  @override
  String get sectionDone => 'منتهية، في انتظار الإغلاق';

  @override
  String get noWorkOrders =>
      'لا توجد أوامر عمل مسندة. اسحب إلى الأسفل للمزامنة.';

  @override
  String get nothingToday => 'لا شيء مبرمج اليوم.';

  @override
  String get scan => 'مسح';

  @override
  String get lockoutRequired => 'الإقفال مطلوب';

  @override
  String get lockoutDone => 'تم الإقفال';

  @override
  String get syncUpToDate => 'محدّث';

  @override
  String syncPending(int count) {
    return '$count في الانتظار';
  }

  @override
  String syncFailed(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count مرفوضة',
      one: 'عملية مرفوضة',
    );
    return '$_temp0';
  }

  @override
  String get syncError => 'خطأ في المزامنة';

  @override
  String get syncRunning => 'جارٍ المزامنة…';

  @override
  String get syncTitle => 'المزامنة';

  @override
  String get syncNow => 'مزامنة';

  @override
  String lastSync(String time) {
    return 'آخر مزامنة: $time';
  }

  @override
  String get neverSynced => 'لم تتم أي مزامنة';

  @override
  String get pendingOperations => 'إدخالات للإرسال';

  @override
  String get noPendingOperations => 'تم إرسال كل شيء.';

  @override
  String get retry => 'إعادة المحاولة';

  @override
  String get retryAll => 'إعادة الكل';

  @override
  String get operationFailed => 'رفضها الخادم';

  @override
  String attempts(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count محاولات',
      one: 'محاولة واحدة',
    );
    return '$_temp0';
  }

  @override
  String get syncResultOffline =>
      'دون اتصال: ستُرسَل الإدخالات عند عودة الشبكة.';

  @override
  String get syncResultDone => 'انتهت المزامنة.';

  @override
  String clockWarning(int minutes) {
    return 'ساعة الهاتف غير صحيحة (فارق $minutes دقيقة مع الخادم). صحّحها في إعدادات الهاتف.';
  }

  @override
  String get opMeterReading => 'قراءة عداد';

  @override
  String get opTransition => 'تغيير الحالة';

  @override
  String get opReport => 'تقرير التدخل';

  @override
  String get opLabor => 'الوقت المستغرق';

  @override
  String get opPhoto => 'صورة';

  @override
  String get opTask => 'خطوة من السلسلة';

  @override
  String get opLockout => 'الإقفال';

  @override
  String get opStockIssue => 'إخراج قطعة';

  @override
  String get opStockReturn => 'إرجاع قطعة';

  @override
  String get opWorkRequest => 'طلب تدخل';

  @override
  String get scanTitle => 'مسح آلة';

  @override
  String get scanHint => 'وجّه الكاميرا نحو ملصق QR الخاص بالآلة.';

  @override
  String get manualEntry => 'إدخال الرمز';

  @override
  String get manualEntryHint => 'رمز الآلة أو رمز QR';

  @override
  String get validate => 'تأكيد';

  @override
  String get qrUnknown => 'رمز QR غير معروف.';

  @override
  String get qrUnknownOffline =>
      'آلة غير معروفة على هذا الهاتف. قم بالمزامنة عبر الشبكة ثم أعد المحاولة.';

  @override
  String get cameraDenied =>
      'تم رفض الوصول إلى الكاميرا. اسمح به في إعدادات الهاتف أو أدخل الرمز.';

  @override
  String get cameraError => 'الكاميرا غير متاحة. أدخل رمز الآلة.';

  @override
  String get torch => 'المصباح';

  @override
  String get equipmentTitle => 'الملف الطبي';

  @override
  String get criticality => 'الأهمية';

  @override
  String get area => 'الورشة / الخط';

  @override
  String get brandModel => 'العلامة · الطراز';

  @override
  String get serialNumber => 'الرقم التسلسلي';

  @override
  String get equipmentDetailsMissing =>
      'ستُحمَّل العدادات والسجل والوثائق في المزامنة القادمة.';

  @override
  String get meters => 'العدادات';

  @override
  String get noMeters => 'لا توجد عدادات.';

  @override
  String get recordReading => 'إدخال قراءة';

  @override
  String readingValue(String unit) {
    return 'القيمة ($unit)';
  }

  @override
  String readingDecreasing(String previous) {
    return 'العداد لا يتراجع: آخر قيمة $previous.';
  }

  @override
  String get readingSaved => 'تم تسجيل القراءة.';

  @override
  String lastReading(String time) {
    return 'آخر قراءة: $time';
  }

  @override
  String get save => 'حفظ';

  @override
  String get cancel => 'إلغاء';

  @override
  String get openWorkOrders => 'أوامر العمل على هذه الآلة';

  @override
  String get history => 'السجل الأخير';

  @override
  String get noHistory => 'لا أحداث حديثة.';

  @override
  String get historyWorkRequest => 'طلب تدخل';

  @override
  String get historyWorkOrder => 'أمر عمل';

  @override
  String get historyPart => 'قطعة مستهلكة';

  @override
  String get documents => 'الوثائق';

  @override
  String get noDocuments => 'لا توجد وثائق.';

  @override
  String get documentOffline =>
      'الوثيقة غير موجودة بعد على الهاتف: افتحها أول مرة مع الشبكة.';

  @override
  String get documentOpenFailed => 'لا يوجد تطبيق لفتح هذه الوثيقة.';

  @override
  String get compatibleParts => 'القطع المتوافقة';

  @override
  String get belowMinimum => 'تحت الحد الأدنى';

  @override
  String get workOrderTitle => 'أمر عمل';

  @override
  String get description => 'الوصف';

  @override
  String get plannedStart => 'مبرمج في';

  @override
  String get dueAt => 'الأجل';

  @override
  String get estimated => 'المدة المقدّرة';

  @override
  String minutes(int count) {
    return '$count د';
  }

  @override
  String get assignees => 'المتدخلون';

  @override
  String get workRequest => 'الطلب';

  @override
  String get preventivePlan => 'الخطة الوقائية';

  @override
  String get downtime => 'توقف الآلة';

  @override
  String downtimeSince(String time) {
    return 'متوقفة منذ $time';
  }

  @override
  String get lockout => 'الإقفال';

  @override
  String get routine => 'سلسلة العمليات';

  @override
  String get labor => 'الأوقات المستغرقة';

  @override
  String get parts => 'القطع';

  @override
  String issued(String quantity) {
    return 'مُخرَج: $quantity';
  }

  @override
  String reserved(String quantity) {
    return 'محجوز: $quantity';
  }

  @override
  String get report => 'التقرير';

  @override
  String get symptom => 'العَرَض';

  @override
  String get cause => 'السبب';

  @override
  String get remedy => 'العلاج';

  @override
  String get notFound => 'غير موجود على هذا الهاتف.';

  @override
  String get settings => 'الإعدادات';

  @override
  String get language => 'اللغة';

  @override
  String get languageSystem => 'الهاتف';

  @override
  String get theme => 'المظهر';

  @override
  String get themeSystem => 'تلقائي';

  @override
  String get themeLight => 'فاتح';

  @override
  String get themeDark => 'داكن';

  @override
  String get account => 'الحساب';

  @override
  String get site => 'الموقع';

  @override
  String get logout => 'تسجيل الخروج';

  @override
  String get logoutConfirmTitle => 'تسجيل الخروج؟';

  @override
  String get logoutConfirm => 'تبقى البيانات على الهاتف.';

  @override
  String logoutConfirmPending(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'تبقى إدخالاتك المعلّقة ($count)',
      one: 'يبقى إدخالك المعلّق',
    );
    return '$_temp0 على الهاتف وسيُرسَل عند الدخول القادم.';
  }

  @override
  String get about => 'حول التطبيق';

  @override
  String get server => 'الخادم';

  @override
  String get statusNew => 'جديد';

  @override
  String get statusPlanned => 'مخطط';

  @override
  String get statusInProgress => 'قيد التنفيذ';

  @override
  String get statusWaitingParts => 'في انتظار قطعة';

  @override
  String get statusDone => 'منتهٍ';

  @override
  String get statusClosed => 'مغلق';

  @override
  String get statusCancelled => 'ملغى';

  @override
  String get typeCorrective => 'تصحيحي';

  @override
  String get typePreventive => 'وقائي';

  @override
  String get typeImprovement => 'تحسين';

  @override
  String get typeInspection => 'تفتيش';

  @override
  String get priorityCritical => 'حرجة';

  @override
  String get priorityHigh => 'عالية';

  @override
  String get priorityMedium => 'متوسطة';

  @override
  String get priorityLow => 'منخفضة';

  @override
  String get equipmentRunning => 'في التشغيل';

  @override
  String get equipmentDown => 'معطل';

  @override
  String get equipmentUnderMaintenance => 'في الصيانة';

  @override
  String get equipmentOutOfService => 'خارج الخدمة';

  @override
  String get criticalityA => 'حرجة';

  @override
  String get criticalityB => 'مهمة';

  @override
  String get criticalityC => 'ثانوية';

  @override
  String get actionStart => 'بدء التدخل';

  @override
  String get actionWaitingParts => 'في انتظار قطعة';

  @override
  String get actionResume => 'استئناف التدخل';

  @override
  String get actionDone => 'إنهاء';

  @override
  String get confirmDoneTitle => 'إنهاء أمر العمل؟';

  @override
  String get confirmDone =>
      'سيُرسَل التقرير والأوقات ووقت إعادة التشغيل إلى المسؤول للإغلاق.';

  @override
  String get confirm => 'تأكيد';

  @override
  String get missingToFinish => 'لإنهاء الأمر، ينقص:';

  @override
  String get missingToStart => 'للبدء، ينقص:';

  @override
  String get preLockout => 'إقفال مُصادَق عليه (خطوات مؤشَّرة وصورة إثبات)';

  @override
  String get preReport => 'التقرير، وفي حالة الإصلاح السبب والعلاج';

  @override
  String get preTasks => 'جميع خطوات المسار';

  @override
  String get preLaborRunning => 'إيقاف المؤقت';

  @override
  String get preLaborRequired => 'وقت عمل واحد على الأقل';

  @override
  String get preRestart => 'وقت إعادة التشغيل (بين بداية التوقف والآن)';

  @override
  String statusSaved(String status) {
    return 'تم حفظ الحالة: $status. يُرسَل عند توفر الشبكة.';
  }

  @override
  String get savedOffline => 'حُفظ على الهاتف. يُرسَل عند توفر الشبكة.';

  @override
  String get notAllowedNow => 'غير ممكن في الحالة الحالية لأمر العمل.';

  @override
  String get lockoutHint =>
      'قبل البدء: أشّر على كل خطوة والتقط صورة للأقفال الموضوعة.';

  @override
  String get lockoutProof => 'صورة الإثبات';

  @override
  String get lockoutProofTaken => 'تم التقاط صورة الإثبات';

  @override
  String get lockoutValidate => 'المصادقة على الإقفال';

  @override
  String lockoutUnchecked(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count خطوات للتأشير',
      one: 'خطوة واحدة للتأشير',
    );
    return '$_temp0';
  }

  @override
  String get lockoutNoProof => 'صورة الإثبات ناقصة';

  @override
  String get lockoutValidated => 'تمت المصادقة على الإقفال.';

  @override
  String get timer => 'المؤقت';

  @override
  String get timerStart => 'تشغيل المؤقت';

  @override
  String get timerStop => 'إيقاف المؤقت';

  @override
  String get addLabor => 'إضافة وقت';

  @override
  String get laborStart => 'البداية';

  @override
  String get laborEnd => 'النهاية';

  @override
  String get laborInvalid =>
      'يجب أن تكون النهاية بعد البداية وليست في المستقبل.';

  @override
  String get pendingSend => 'في انتظار الإرسال';

  @override
  String get measure => 'إدخال القياس';

  @override
  String get outOfRange => 'خارج التفاوت';

  @override
  String get tolerance => 'التفاوت';

  @override
  String get takePhoto => 'التقاط الصورة';

  @override
  String get photoTaken => 'تم التقاط الصورة';

  @override
  String get comment => 'تعليق';

  @override
  String get routineLocked => 'يُملأ المسار أثناء التدخل.';

  @override
  String get issuePart => 'إخراج قطعة';

  @override
  String get returnPart => 'إرجاع';

  @override
  String get quantity => 'الكمية';

  @override
  String get part => 'القطعة';

  @override
  String available(String quantity) {
    return 'المتوفر: $quantity';
  }

  @override
  String get overAvailable =>
      'أكثر من المتوفر المعروف: قد يُرفض الإخراج وسيتم إبلاغ أمين المخزن.';

  @override
  String returnExceeds(String issued) {
    return 'الإرجاع أكبر من الكمية المخرجة ($issued).';
  }

  @override
  String movementIssue(String quantity) {
    return 'إخراج $quantity';
  }

  @override
  String movementReturn(String quantity) {
    return 'إرجاع $quantity';
  }

  @override
  String get noPartsYet => 'لم تُخرَج أي قطعة.';

  @override
  String get noPartToIssue =>
      'لا توجد قطعة معروفة لهذه الآلة. قم بالمزامنة مع الشبكة.';

  @override
  String get actionReport => 'تقرير التدخل';

  @override
  String get saveReport => 'حفظ التقرير';

  @override
  String get reportSaved => 'تم حفظ التقرير.';

  @override
  String get noCode => '—';

  @override
  String get restartTime => 'إعادة التشغيل';

  @override
  String get restartNow => 'الآن';

  @override
  String get restartPick => 'اختيار الوقت';

  @override
  String get restartMissing => 'الوقت غير مُدخَل';

  @override
  String get photos => 'الصور والتوقيع';

  @override
  String get photoBefore => 'صورة قبل';

  @override
  String get photoAfter => 'صورة بعد';

  @override
  String get signature => 'التوقيع';

  @override
  String get signatureHint => 'وقّع بإصبعك داخل الإطار.';

  @override
  String get signatureClear => 'مسح';

  @override
  String get photoSaved => 'تم حفظ الصورة.';

  @override
  String get signatureSaved => 'تم حفظ التوقيع.';

  @override
  String attachmentsSent(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count ملفات مُرسَلة',
      one: 'ملف واحد مُرسَل',
    );
    return '$_temp0';
  }

  @override
  String get cameraUnavailable => 'الكاميرا غير متاحة.';

  @override
  String get kindPhotoBefore => 'قبل';

  @override
  String get kindPhotoAfter => 'بعد';

  @override
  String get kindSignature => 'التوقيع';

  @override
  String get kindLotoProof => 'إثبات الإقفال';

  @override
  String get kindTaskPhoto => 'خطوة المسار';

  @override
  String get reportFailure => 'الإبلاغ عن عطل';

  @override
  String get workRequestTitle => 'طلب تدخل';

  @override
  String get whatHappens => 'ماذا يحدث؟';

  @override
  String get urgency => 'الاستعجال';

  @override
  String get machineStopped => 'الآلة متوقفة';

  @override
  String get symptomOptional => 'العَرَض (اختياري)';

  @override
  String get addPhoto => 'إضافة صورة';

  @override
  String get send => 'إرسال';

  @override
  String get workRequestSaved => 'تم حفظ الطلب: يُرسَل عند توفر الشبكة.';

  @override
  String photosCount(int count) {
    return '$count/5 صور';
  }

  @override
  String get errorLockout =>
      'الإقفال غير مكتمل: خطوات غير مؤشَّرة أو صورة إثبات ناقصة.';

  @override
  String get errorPrecondition =>
      'شرط غير مستوفى على الخادم لتغيير الحالة هذا.';

  @override
  String get errorNotEditable =>
      'لم يعد أمر العمل قابلاً للتعديل في حالته الحالية.';

  @override
  String get errorReturnExceeds => 'الإرجاع أكبر من إخراجات أمر العمل.';

  @override
  String get errorInvalidTime => 'وقت مرفوض: تحقّق من ساعة الهاتف.';

  @override
  String get errorFileMissing => 'ملف الصورة غير موجود على الهاتف.';

  @override
  String get notifications => 'الإشعارات';

  @override
  String get pushEnabled => 'مفعّلة: يتم إخطارك بأوامر العمل المسندة.';

  @override
  String get pushDisabled => 'غير مهيأة في هذا الإصدار من التطبيق.';

  @override
  String get pushChannelUrgent => 'أوامر عمل عاجلة';

  @override
  String get pushChannelDefault => 'أوامر عمل مسندة';

  @override
  String get removedFromWorkOrder =>
      'تم سحبك من أمر العمل هذا. إدخالاتك السابقة للسحب تُرسل إلى المسؤول، والإدخالات اللاحقة لن تُقبل.';

  @override
  String conflictPending(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count إدخالات في انتظار قرار المسؤول (تعارضات في المزامنة).',
      one: 'إدخال واحد في انتظار قرار المسؤول (تعارض في المزامنة).',
    );
    return '$_temp0';
  }

  @override
  String get errorRemovedFromWorkOrder =>
      'تم سحبك من أمر العمل: إدخال بعد السحب، رفضه الخادم.';
}
