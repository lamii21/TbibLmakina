import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:intl/intl.dart' as intl;

import 'app_localizations_ar.dart';
import 'app_localizations_fr.dart';

// ignore_for_file: type=lint

/// Callers can lookup localized strings with an instance of AppLocalizations
/// returned by `AppLocalizations.of(context)`.
///
/// Applications need to include `AppLocalizations.delegate()` in their app's
/// `localizationDelegates` list, and the locales they support in the app's
/// `supportedLocales` list. For example:
///
/// ```dart
/// import 'gen/app_localizations.dart';
///
/// return MaterialApp(
///   localizationsDelegates: AppLocalizations.localizationsDelegates,
///   supportedLocales: AppLocalizations.supportedLocales,
///   home: MyApplicationHome(),
/// );
/// ```
///
/// ## Update pubspec.yaml
///
/// Please make sure to update your pubspec.yaml to include the following
/// packages:
///
/// ```yaml
/// dependencies:
///   # Internationalization support.
///   flutter_localizations:
///     sdk: flutter
///   intl: any # Use the pinned version from flutter_localizations
///
///   # Rest of dependencies
/// ```
///
/// ## iOS Applications
///
/// iOS applications define key application metadata, including supported
/// locales, in an Info.plist file that is built into the application bundle.
/// To configure the locales supported by your app, you’ll need to edit this
/// file.
///
/// First, open your project’s ios/Runner.xcworkspace Xcode workspace file.
/// Then, in the Project Navigator, open the Info.plist file under the Runner
/// project’s Runner folder.
///
/// Next, select the Information Property List item, select Add Item from the
/// Editor menu, then select Localizations from the pop-up menu.
///
/// Select and expand the newly-created Localizations item then, for each
/// locale your application supports, add a new item and select the locale
/// you wish to add from the pop-up menu in the Value field. This list should
/// be consistent with the languages listed in the AppLocalizations.supportedLocales
/// property.
abstract class AppLocalizations {
  AppLocalizations(String locale)
    : localeName = intl.Intl.canonicalizedLocale(locale.toString());

  final String localeName;

  static AppLocalizations of(BuildContext context) {
    return Localizations.of<AppLocalizations>(context, AppLocalizations)!;
  }

  static const LocalizationsDelegate<AppLocalizations> delegate =
      _AppLocalizationsDelegate();

  /// A list of this localizations delegate along with the default localizations
  /// delegates.
  ///
  /// Returns a list of localizations delegates containing this delegate along with
  /// GlobalMaterialLocalizations.delegate, GlobalCupertinoLocalizations.delegate,
  /// and GlobalWidgetsLocalizations.delegate.
  ///
  /// Additional delegates can be added by appending to this list in
  /// MaterialApp. This list does not have to be used at all if a custom list
  /// of delegates is preferred or required.
  static const List<LocalizationsDelegate<dynamic>> localizationsDelegates =
      <LocalizationsDelegate<dynamic>>[
        delegate,
        GlobalMaterialLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
      ];

  /// A list of this localizations delegate's supported locales.
  static const List<Locale> supportedLocales = <Locale>[
    Locale('ar'),
    Locale('fr'),
  ];

  /// No description provided for @appTitle.
  ///
  /// In fr, this message translates to:
  /// **'TbibLmakina'**
  String get appTitle;

  /// No description provided for @slogan.
  ///
  /// In fr, this message translates to:
  /// **'Tbib lmakina, ta bla réseau'**
  String get slogan;

  /// No description provided for @loginTitle.
  ///
  /// In fr, this message translates to:
  /// **'Connexion technicien'**
  String get loginTitle;

  /// No description provided for @email.
  ///
  /// In fr, this message translates to:
  /// **'Adresse e-mail'**
  String get email;

  /// No description provided for @password.
  ///
  /// In fr, this message translates to:
  /// **'Mot de passe'**
  String get password;

  /// No description provided for @showPassword.
  ///
  /// In fr, this message translates to:
  /// **'Afficher le mot de passe'**
  String get showPassword;

  /// No description provided for @hidePassword.
  ///
  /// In fr, this message translates to:
  /// **'Masquer le mot de passe'**
  String get hidePassword;

  /// No description provided for @signIn.
  ///
  /// In fr, this message translates to:
  /// **'Se connecter'**
  String get signIn;

  /// No description provided for @fieldRequired.
  ///
  /// In fr, this message translates to:
  /// **'Champ obligatoire'**
  String get fieldRequired;

  /// No description provided for @invalidNumber.
  ///
  /// In fr, this message translates to:
  /// **'Nombre invalide'**
  String get invalidNumber;

  /// No description provided for @sessionExpired.
  ///
  /// In fr, this message translates to:
  /// **'Votre session a expiré. Reconnectez-vous pour reprendre la synchronisation.'**
  String get sessionExpired;

  /// No description provided for @sessionExpiredWithPending.
  ///
  /// In fr, this message translates to:
  /// **'Votre session a expiré. Reconnectez-vous : {count, plural, =1{votre saisie en attente sera envoyée} other{vos {count} saisies en attente seront envoyées}} ensuite, rien n\'est perdu.'**
  String sessionExpiredWithPending(int count);

  /// No description provided for @errorInvalidCredentials.
  ///
  /// In fr, this message translates to:
  /// **'E-mail ou mot de passe incorrect.'**
  String get errorInvalidCredentials;

  /// No description provided for @errorAccountLocked.
  ///
  /// In fr, this message translates to:
  /// **'Compte verrouillé après plusieurs échecs. Réessayez dans 15 minutes.'**
  String get errorAccountLocked;

  /// No description provided for @errorNetwork.
  ///
  /// In fr, this message translates to:
  /// **'Pas de connexion au serveur. Vérifiez le réseau.'**
  String get errorNetwork;

  /// No description provided for @errorAccessDenied.
  ///
  /// In fr, this message translates to:
  /// **'Action non autorisée pour votre compte.'**
  String get errorAccessDenied;

  /// No description provided for @errorNotFound.
  ///
  /// In fr, this message translates to:
  /// **'Élément introuvable sur le serveur.'**
  String get errorNotFound;

  /// No description provided for @errorConcurrent.
  ///
  /// In fr, this message translates to:
  /// **'Modifié entre-temps par quelqu\'un d\'autre.'**
  String get errorConcurrent;

  /// No description provided for @errorMeterDecreasing.
  ///
  /// In fr, this message translates to:
  /// **'Valeur inférieure au dernier relevé du compteur.'**
  String get errorMeterDecreasing;

  /// No description provided for @errorInsufficientStock.
  ///
  /// In fr, this message translates to:
  /// **'Stock insuffisant : le magasinier a été prévenu.'**
  String get errorInsufficientStock;

  /// No description provided for @errorInvalidTransition.
  ///
  /// In fr, this message translates to:
  /// **'Changement de statut impossible depuis l\'état actuel.'**
  String get errorInvalidTransition;

  /// No description provided for @errorValidation.
  ///
  /// In fr, this message translates to:
  /// **'Données refusées par le serveur.'**
  String get errorValidation;

  /// No description provided for @errorNotTechnician.
  ///
  /// In fr, this message translates to:
  /// **'Cette application est réservée aux techniciens de maintenance.'**
  String get errorNotTechnician;

  /// No description provided for @errorOtherOwner.
  ///
  /// In fr, this message translates to:
  /// **'Ce téléphone contient {count, plural, =1{une saisie} other{{count} saisies}} de {name} pas encore {count, plural, =1{envoyée} other{envoyées}}. Demandez à {name} de se reconnecter pour synchroniser, puis réessayez.'**
  String errorOtherOwner(int count, String name);

  /// No description provided for @errorGeneric.
  ///
  /// In fr, this message translates to:
  /// **'Erreur : {code}'**
  String errorGeneric(String code);

  /// No description provided for @myWorkOrders.
  ///
  /// In fr, this message translates to:
  /// **'Mes OT du jour'**
  String get myWorkOrders;

  /// No description provided for @sectionToday.
  ///
  /// In fr, this message translates to:
  /// **'Aujourd\'hui'**
  String get sectionToday;

  /// No description provided for @sectionUpcoming.
  ///
  /// In fr, this message translates to:
  /// **'À venir'**
  String get sectionUpcoming;

  /// No description provided for @sectionDone.
  ///
  /// In fr, this message translates to:
  /// **'Terminés, en attente de clôture'**
  String get sectionDone;

  /// No description provided for @noWorkOrders.
  ///
  /// In fr, this message translates to:
  /// **'Aucun OT affecté. Tirez vers le bas pour synchroniser.'**
  String get noWorkOrders;

  /// No description provided for @nothingToday.
  ///
  /// In fr, this message translates to:
  /// **'Rien de prévu aujourd\'hui.'**
  String get nothingToday;

  /// No description provided for @scan.
  ///
  /// In fr, this message translates to:
  /// **'Scanner'**
  String get scan;

  /// No description provided for @lockoutRequired.
  ///
  /// In fr, this message translates to:
  /// **'Consignation à faire'**
  String get lockoutRequired;

  /// No description provided for @lockoutDone.
  ///
  /// In fr, this message translates to:
  /// **'Consignation faite'**
  String get lockoutDone;

  /// No description provided for @syncUpToDate.
  ///
  /// In fr, this message translates to:
  /// **'À jour'**
  String get syncUpToDate;

  /// No description provided for @syncPending.
  ///
  /// In fr, this message translates to:
  /// **'{count} en attente'**
  String syncPending(int count);

  /// No description provided for @syncFailed.
  ///
  /// In fr, this message translates to:
  /// **'{count, plural, =1{1 refusée} other{{count} refusées}}'**
  String syncFailed(int count);

  /// No description provided for @syncError.
  ///
  /// In fr, this message translates to:
  /// **'Erreur de synchro'**
  String get syncError;

  /// No description provided for @syncRunning.
  ///
  /// In fr, this message translates to:
  /// **'Synchronisation…'**
  String get syncRunning;

  /// No description provided for @syncTitle.
  ///
  /// In fr, this message translates to:
  /// **'Synchronisation'**
  String get syncTitle;

  /// No description provided for @syncNow.
  ///
  /// In fr, this message translates to:
  /// **'Synchroniser'**
  String get syncNow;

  /// No description provided for @lastSync.
  ///
  /// In fr, this message translates to:
  /// **'Dernière synchro : {time}'**
  String lastSync(String time);

  /// No description provided for @neverSynced.
  ///
  /// In fr, this message translates to:
  /// **'Jamais synchronisé'**
  String get neverSynced;

  /// No description provided for @pendingOperations.
  ///
  /// In fr, this message translates to:
  /// **'Saisies à envoyer'**
  String get pendingOperations;

  /// No description provided for @noPendingOperations.
  ///
  /// In fr, this message translates to:
  /// **'Tout est envoyé.'**
  String get noPendingOperations;

  /// No description provided for @retry.
  ///
  /// In fr, this message translates to:
  /// **'Réessayer'**
  String get retry;

  /// No description provided for @retryAll.
  ///
  /// In fr, this message translates to:
  /// **'Tout réessayer'**
  String get retryAll;

  /// No description provided for @operationFailed.
  ///
  /// In fr, this message translates to:
  /// **'Refusée par le serveur'**
  String get operationFailed;

  /// No description provided for @attempts.
  ///
  /// In fr, this message translates to:
  /// **'{count, plural, =1{1 tentative} other{{count} tentatives}}'**
  String attempts(int count);

  /// No description provided for @syncResultOffline.
  ///
  /// In fr, this message translates to:
  /// **'Hors ligne : les saisies seront envoyées au retour du réseau.'**
  String get syncResultOffline;

  /// No description provided for @syncResultDone.
  ///
  /// In fr, this message translates to:
  /// **'Synchronisation terminée.'**
  String get syncResultDone;

  /// No description provided for @clockWarning.
  ///
  /// In fr, this message translates to:
  /// **'L\'heure du téléphone est incorrecte (écart de {minutes} min avec le serveur). Corrigez-la dans les réglages du téléphone.'**
  String clockWarning(int minutes);

  /// No description provided for @opMeterReading.
  ///
  /// In fr, this message translates to:
  /// **'Relevé de compteur'**
  String get opMeterReading;

  /// No description provided for @opTransition.
  ///
  /// In fr, this message translates to:
  /// **'Changement de statut'**
  String get opTransition;

  /// No description provided for @opReport.
  ///
  /// In fr, this message translates to:
  /// **'Rapport d\'intervention'**
  String get opReport;

  /// No description provided for @opLabor.
  ///
  /// In fr, this message translates to:
  /// **'Temps passé'**
  String get opLabor;

  /// No description provided for @opPhoto.
  ///
  /// In fr, this message translates to:
  /// **'Photo'**
  String get opPhoto;

  /// No description provided for @opTask.
  ///
  /// In fr, this message translates to:
  /// **'Étape de gamme'**
  String get opTask;

  /// No description provided for @opLockout.
  ///
  /// In fr, this message translates to:
  /// **'Consignation'**
  String get opLockout;

  /// No description provided for @opStockIssue.
  ///
  /// In fr, this message translates to:
  /// **'Sortie de pièce'**
  String get opStockIssue;

  /// No description provided for @opStockReturn.
  ///
  /// In fr, this message translates to:
  /// **'Retour de pièce'**
  String get opStockReturn;

  /// No description provided for @opWorkRequest.
  ///
  /// In fr, this message translates to:
  /// **'Demande d\'intervention'**
  String get opWorkRequest;

  /// No description provided for @scanTitle.
  ///
  /// In fr, this message translates to:
  /// **'Scanner une machine'**
  String get scanTitle;

  /// No description provided for @scanHint.
  ///
  /// In fr, this message translates to:
  /// **'Visez l\'étiquette QR de la machine.'**
  String get scanHint;

  /// No description provided for @manualEntry.
  ///
  /// In fr, this message translates to:
  /// **'Saisir le code'**
  String get manualEntry;

  /// No description provided for @manualEntryHint.
  ///
  /// In fr, this message translates to:
  /// **'Code machine ou code QR'**
  String get manualEntryHint;

  /// No description provided for @validate.
  ///
  /// In fr, this message translates to:
  /// **'Valider'**
  String get validate;

  /// No description provided for @qrUnknown.
  ///
  /// In fr, this message translates to:
  /// **'QR code inconnu.'**
  String get qrUnknown;

  /// No description provided for @qrUnknownOffline.
  ///
  /// In fr, this message translates to:
  /// **'Machine inconnue sur ce téléphone. Synchronisez avec le réseau puis réessayez.'**
  String get qrUnknownOffline;

  /// No description provided for @cameraDenied.
  ///
  /// In fr, this message translates to:
  /// **'Accès à la caméra refusé. Autorisez-le dans les réglages du téléphone ou saisissez le code.'**
  String get cameraDenied;

  /// No description provided for @cameraError.
  ///
  /// In fr, this message translates to:
  /// **'Caméra indisponible. Saisissez le code de la machine.'**
  String get cameraError;

  /// No description provided for @torch.
  ///
  /// In fr, this message translates to:
  /// **'Lampe'**
  String get torch;

  /// No description provided for @equipmentTitle.
  ///
  /// In fr, this message translates to:
  /// **'Dossier médical'**
  String get equipmentTitle;

  /// No description provided for @criticality.
  ///
  /// In fr, this message translates to:
  /// **'Criticité'**
  String get criticality;

  /// No description provided for @area.
  ///
  /// In fr, this message translates to:
  /// **'Atelier / ligne'**
  String get area;

  /// No description provided for @brandModel.
  ///
  /// In fr, this message translates to:
  /// **'Marque · modèle'**
  String get brandModel;

  /// No description provided for @serialNumber.
  ///
  /// In fr, this message translates to:
  /// **'N° de série'**
  String get serialNumber;

  /// No description provided for @equipmentDetailsMissing.
  ///
  /// In fr, this message translates to:
  /// **'Compteurs, historique et documents seront téléchargés à la prochaine synchro.'**
  String get equipmentDetailsMissing;

  /// No description provided for @meters.
  ///
  /// In fr, this message translates to:
  /// **'Compteurs'**
  String get meters;

  /// No description provided for @noMeters.
  ///
  /// In fr, this message translates to:
  /// **'Aucun compteur.'**
  String get noMeters;

  /// No description provided for @recordReading.
  ///
  /// In fr, this message translates to:
  /// **'Saisir un relevé'**
  String get recordReading;

  /// No description provided for @readingValue.
  ///
  /// In fr, this message translates to:
  /// **'Valeur ({unit})'**
  String readingValue(String unit);

  /// No description provided for @readingDecreasing.
  ///
  /// In fr, this message translates to:
  /// **'Un compteur ne recule pas : dernière valeur {previous}.'**
  String readingDecreasing(String previous);

  /// No description provided for @readingSaved.
  ///
  /// In fr, this message translates to:
  /// **'Relevé enregistré.'**
  String get readingSaved;

  /// No description provided for @lastReading.
  ///
  /// In fr, this message translates to:
  /// **'Dernier relevé : {time}'**
  String lastReading(String time);

  /// No description provided for @save.
  ///
  /// In fr, this message translates to:
  /// **'Enregistrer'**
  String get save;

  /// No description provided for @cancel.
  ///
  /// In fr, this message translates to:
  /// **'Annuler'**
  String get cancel;

  /// No description provided for @openWorkOrders.
  ///
  /// In fr, this message translates to:
  /// **'OT sur cette machine'**
  String get openWorkOrders;

  /// No description provided for @history.
  ///
  /// In fr, this message translates to:
  /// **'Historique récent'**
  String get history;

  /// No description provided for @noHistory.
  ///
  /// In fr, this message translates to:
  /// **'Aucun événement récent.'**
  String get noHistory;

  /// No description provided for @historyWorkRequest.
  ///
  /// In fr, this message translates to:
  /// **'Demande d\'intervention'**
  String get historyWorkRequest;

  /// No description provided for @historyWorkOrder.
  ///
  /// In fr, this message translates to:
  /// **'Ordre de travail'**
  String get historyWorkOrder;

  /// No description provided for @historyPart.
  ///
  /// In fr, this message translates to:
  /// **'Pièce consommée'**
  String get historyPart;

  /// No description provided for @documents.
  ///
  /// In fr, this message translates to:
  /// **'Documents'**
  String get documents;

  /// No description provided for @noDocuments.
  ///
  /// In fr, this message translates to:
  /// **'Aucun document.'**
  String get noDocuments;

  /// No description provided for @documentOffline.
  ///
  /// In fr, this message translates to:
  /// **'Document pas encore sur le téléphone : ouvrez-le une première fois avec le réseau.'**
  String get documentOffline;

  /// No description provided for @documentOpenFailed.
  ///
  /// In fr, this message translates to:
  /// **'Aucune application pour ouvrir ce document.'**
  String get documentOpenFailed;

  /// No description provided for @compatibleParts.
  ///
  /// In fr, this message translates to:
  /// **'Pièces compatibles'**
  String get compatibleParts;

  /// No description provided for @belowMinimum.
  ///
  /// In fr, this message translates to:
  /// **'Sous le seuil'**
  String get belowMinimum;

  /// No description provided for @workOrderTitle.
  ///
  /// In fr, this message translates to:
  /// **'Ordre de travail'**
  String get workOrderTitle;

  /// No description provided for @description.
  ///
  /// In fr, this message translates to:
  /// **'Description'**
  String get description;

  /// No description provided for @plannedStart.
  ///
  /// In fr, this message translates to:
  /// **'Prévu le'**
  String get plannedStart;

  /// No description provided for @dueAt.
  ///
  /// In fr, this message translates to:
  /// **'Échéance'**
  String get dueAt;

  /// No description provided for @estimated.
  ///
  /// In fr, this message translates to:
  /// **'Durée estimée'**
  String get estimated;

  /// No description provided for @minutes.
  ///
  /// In fr, this message translates to:
  /// **'{count} min'**
  String minutes(int count);

  /// No description provided for @assignees.
  ///
  /// In fr, this message translates to:
  /// **'Intervenants'**
  String get assignees;

  /// No description provided for @workRequest.
  ///
  /// In fr, this message translates to:
  /// **'Demande'**
  String get workRequest;

  /// No description provided for @preventivePlan.
  ///
  /// In fr, this message translates to:
  /// **'Plan préventif'**
  String get preventivePlan;

  /// No description provided for @downtime.
  ///
  /// In fr, this message translates to:
  /// **'Arrêt machine'**
  String get downtime;

  /// No description provided for @downtimeSince.
  ///
  /// In fr, this message translates to:
  /// **'À l\'arrêt depuis {time}'**
  String downtimeSince(String time);

  /// No description provided for @lockout.
  ///
  /// In fr, this message translates to:
  /// **'Consignation'**
  String get lockout;

  /// No description provided for @routine.
  ///
  /// In fr, this message translates to:
  /// **'Gamme'**
  String get routine;

  /// No description provided for @labor.
  ///
  /// In fr, this message translates to:
  /// **'Temps passés'**
  String get labor;

  /// No description provided for @parts.
  ///
  /// In fr, this message translates to:
  /// **'Pièces'**
  String get parts;

  /// No description provided for @issued.
  ///
  /// In fr, this message translates to:
  /// **'Sorti : {quantity}'**
  String issued(String quantity);

  /// No description provided for @reserved.
  ///
  /// In fr, this message translates to:
  /// **'Réservé : {quantity}'**
  String reserved(String quantity);

  /// No description provided for @report.
  ///
  /// In fr, this message translates to:
  /// **'Rapport'**
  String get report;

  /// No description provided for @symptom.
  ///
  /// In fr, this message translates to:
  /// **'Symptôme'**
  String get symptom;

  /// No description provided for @cause.
  ///
  /// In fr, this message translates to:
  /// **'Cause'**
  String get cause;

  /// No description provided for @remedy.
  ///
  /// In fr, this message translates to:
  /// **'Remède'**
  String get remedy;

  /// No description provided for @notFound.
  ///
  /// In fr, this message translates to:
  /// **'Introuvable sur ce téléphone.'**
  String get notFound;

  /// No description provided for @settings.
  ///
  /// In fr, this message translates to:
  /// **'Réglages'**
  String get settings;

  /// No description provided for @language.
  ///
  /// In fr, this message translates to:
  /// **'Langue'**
  String get language;

  /// No description provided for @languageSystem.
  ///
  /// In fr, this message translates to:
  /// **'Téléphone'**
  String get languageSystem;

  /// No description provided for @theme.
  ///
  /// In fr, this message translates to:
  /// **'Thème'**
  String get theme;

  /// No description provided for @themeSystem.
  ///
  /// In fr, this message translates to:
  /// **'Auto'**
  String get themeSystem;

  /// No description provided for @themeLight.
  ///
  /// In fr, this message translates to:
  /// **'Clair'**
  String get themeLight;

  /// No description provided for @themeDark.
  ///
  /// In fr, this message translates to:
  /// **'Sombre'**
  String get themeDark;

  /// No description provided for @account.
  ///
  /// In fr, this message translates to:
  /// **'Compte'**
  String get account;

  /// No description provided for @site.
  ///
  /// In fr, this message translates to:
  /// **'Site'**
  String get site;

  /// No description provided for @logout.
  ///
  /// In fr, this message translates to:
  /// **'Se déconnecter'**
  String get logout;

  /// No description provided for @logoutConfirmTitle.
  ///
  /// In fr, this message translates to:
  /// **'Se déconnecter ?'**
  String get logoutConfirmTitle;

  /// No description provided for @logoutConfirm.
  ///
  /// In fr, this message translates to:
  /// **'Les données restent sur le téléphone.'**
  String get logoutConfirm;

  /// No description provided for @logoutConfirmPending.
  ///
  /// In fr, this message translates to:
  /// **'{count, plural, =1{Votre saisie en attente reste} other{Vos {count} saisies en attente restent}} sur le téléphone et {count, plural, =1{sera envoyée} other{seront envoyées}} à la prochaine connexion.'**
  String logoutConfirmPending(int count);

  /// No description provided for @about.
  ///
  /// In fr, this message translates to:
  /// **'À propos'**
  String get about;

  /// No description provided for @server.
  ///
  /// In fr, this message translates to:
  /// **'Serveur'**
  String get server;

  /// No description provided for @statusNew.
  ///
  /// In fr, this message translates to:
  /// **'Nouveau'**
  String get statusNew;

  /// No description provided for @statusPlanned.
  ///
  /// In fr, this message translates to:
  /// **'Planifié'**
  String get statusPlanned;

  /// No description provided for @statusInProgress.
  ///
  /// In fr, this message translates to:
  /// **'En cours'**
  String get statusInProgress;

  /// No description provided for @statusWaitingParts.
  ///
  /// In fr, this message translates to:
  /// **'En attente de pièce'**
  String get statusWaitingParts;

  /// No description provided for @statusDone.
  ///
  /// In fr, this message translates to:
  /// **'Terminé'**
  String get statusDone;

  /// No description provided for @statusClosed.
  ///
  /// In fr, this message translates to:
  /// **'Clôturé'**
  String get statusClosed;

  /// No description provided for @statusCancelled.
  ///
  /// In fr, this message translates to:
  /// **'Annulé'**
  String get statusCancelled;

  /// No description provided for @typeCorrective.
  ///
  /// In fr, this message translates to:
  /// **'Correctif'**
  String get typeCorrective;

  /// No description provided for @typePreventive.
  ///
  /// In fr, this message translates to:
  /// **'Préventif'**
  String get typePreventive;

  /// No description provided for @typeImprovement.
  ///
  /// In fr, this message translates to:
  /// **'Amélioration'**
  String get typeImprovement;

  /// No description provided for @typeInspection.
  ///
  /// In fr, this message translates to:
  /// **'Inspection'**
  String get typeInspection;

  /// No description provided for @priorityCritical.
  ///
  /// In fr, this message translates to:
  /// **'Critique'**
  String get priorityCritical;

  /// No description provided for @priorityHigh.
  ///
  /// In fr, this message translates to:
  /// **'Haute'**
  String get priorityHigh;

  /// No description provided for @priorityMedium.
  ///
  /// In fr, this message translates to:
  /// **'Moyenne'**
  String get priorityMedium;

  /// No description provided for @priorityLow.
  ///
  /// In fr, this message translates to:
  /// **'Faible'**
  String get priorityLow;

  /// No description provided for @equipmentRunning.
  ///
  /// In fr, this message translates to:
  /// **'En marche'**
  String get equipmentRunning;

  /// No description provided for @equipmentDown.
  ///
  /// In fr, this message translates to:
  /// **'En panne'**
  String get equipmentDown;

  /// No description provided for @equipmentUnderMaintenance.
  ///
  /// In fr, this message translates to:
  /// **'En maintenance'**
  String get equipmentUnderMaintenance;

  /// No description provided for @equipmentOutOfService.
  ///
  /// In fr, this message translates to:
  /// **'Hors service'**
  String get equipmentOutOfService;

  /// No description provided for @criticalityA.
  ///
  /// In fr, this message translates to:
  /// **'Critique'**
  String get criticalityA;

  /// No description provided for @criticalityB.
  ///
  /// In fr, this message translates to:
  /// **'Importante'**
  String get criticalityB;

  /// No description provided for @criticalityC.
  ///
  /// In fr, this message translates to:
  /// **'Secondaire'**
  String get criticalityC;
}

class _AppLocalizationsDelegate
    extends LocalizationsDelegate<AppLocalizations> {
  const _AppLocalizationsDelegate();

  @override
  Future<AppLocalizations> load(Locale locale) {
    return SynchronousFuture<AppLocalizations>(lookupAppLocalizations(locale));
  }

  @override
  bool isSupported(Locale locale) =>
      <String>['ar', 'fr'].contains(locale.languageCode);

  @override
  bool shouldReload(_AppLocalizationsDelegate old) => false;
}

AppLocalizations lookupAppLocalizations(Locale locale) {
  // Lookup logic when only language code is specified.
  switch (locale.languageCode) {
    case 'ar':
      return AppLocalizationsAr();
    case 'fr':
      return AppLocalizationsFr();
  }

  throw FlutterError(
    'AppLocalizations.delegate failed to load unsupported locale "$locale". This is likely '
    'an issue with the localizations generation tool. Please file an issue '
    'on GitHub with a reproducible sample app and the gen-l10n configuration '
    'that was used.',
  );
}
