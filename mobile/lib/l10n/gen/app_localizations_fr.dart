// ignore: unused_import
import 'package:intl/intl.dart' as intl;

import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for French (`fr`).
class AppLocalizationsFr extends AppLocalizations {
  AppLocalizationsFr([String locale = 'fr']) : super(locale);

  @override
  String get appTitle => 'TbibLmakina';

  @override
  String get slogan => 'Tbib lmakina, ta bla réseau';

  @override
  String get loginTitle => 'Connexion technicien';

  @override
  String get email => 'Adresse e-mail';

  @override
  String get password => 'Mot de passe';

  @override
  String get showPassword => 'Afficher le mot de passe';

  @override
  String get hidePassword => 'Masquer le mot de passe';

  @override
  String get signIn => 'Se connecter';

  @override
  String get fieldRequired => 'Champ obligatoire';

  @override
  String get invalidNumber => 'Nombre invalide';

  @override
  String get sessionExpired =>
      'Votre session a expiré. Reconnectez-vous pour reprendre la synchronisation.';

  @override
  String sessionExpiredWithPending(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'vos $count saisies en attente seront envoyées',
      one: 'votre saisie en attente sera envoyée',
    );
    return 'Votre session a expiré. Reconnectez-vous : $_temp0 ensuite, rien n\'est perdu.';
  }

  @override
  String get errorInvalidCredentials => 'E-mail ou mot de passe incorrect.';

  @override
  String get errorAccountLocked =>
      'Compte verrouillé après plusieurs échecs. Réessayez dans 15 minutes.';

  @override
  String get errorNetwork => 'Pas de connexion au serveur. Vérifiez le réseau.';

  @override
  String get errorAccessDenied => 'Action non autorisée pour votre compte.';

  @override
  String get errorNotFound => 'Élément introuvable sur le serveur.';

  @override
  String get errorConcurrent => 'Modifié entre-temps par quelqu\'un d\'autre.';

  @override
  String get errorMeterDecreasing =>
      'Valeur inférieure au dernier relevé du compteur.';

  @override
  String get errorInsufficientStock =>
      'Stock insuffisant : le magasinier a été prévenu.';

  @override
  String get errorInvalidTransition =>
      'Changement de statut impossible depuis l\'état actuel.';

  @override
  String get errorValidation => 'Données refusées par le serveur.';

  @override
  String get errorNotTechnician =>
      'Cette application est réservée aux techniciens de maintenance.';

  @override
  String errorOtherOwner(int count, String name) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count saisies',
      one: 'une saisie',
    );
    String _temp1 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'envoyées',
      one: 'envoyée',
    );
    return 'Ce téléphone contient $_temp0 de $name pas encore $_temp1. Demandez à $name de se reconnecter pour synchroniser, puis réessayez.';
  }

  @override
  String errorGeneric(String code) {
    return 'Erreur : $code';
  }

  @override
  String get myWorkOrders => 'Mes OT du jour';

  @override
  String get sectionToday => 'Aujourd\'hui';

  @override
  String get sectionUpcoming => 'À venir';

  @override
  String get sectionDone => 'Terminés, en attente de clôture';

  @override
  String get noWorkOrders =>
      'Aucun OT affecté. Tirez vers le bas pour synchroniser.';

  @override
  String get nothingToday => 'Rien de prévu aujourd\'hui.';

  @override
  String get scan => 'Scanner';

  @override
  String get lockoutRequired => 'Consignation à faire';

  @override
  String get lockoutDone => 'Consignation faite';

  @override
  String get syncUpToDate => 'À jour';

  @override
  String syncPending(int count) {
    return '$count en attente';
  }

  @override
  String syncFailed(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count refusées',
      one: '1 refusée',
    );
    return '$_temp0';
  }

  @override
  String get syncError => 'Erreur de synchro';

  @override
  String get syncRunning => 'Synchronisation…';

  @override
  String get syncTitle => 'Synchronisation';

  @override
  String get syncNow => 'Synchroniser';

  @override
  String lastSync(String time) {
    return 'Dernière synchro : $time';
  }

  @override
  String get neverSynced => 'Jamais synchronisé';

  @override
  String get pendingOperations => 'Saisies à envoyer';

  @override
  String get noPendingOperations => 'Tout est envoyé.';

  @override
  String get retry => 'Réessayer';

  @override
  String get retryAll => 'Tout réessayer';

  @override
  String get operationFailed => 'Refusée par le serveur';

  @override
  String attempts(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count tentatives',
      one: '1 tentative',
    );
    return '$_temp0';
  }

  @override
  String get syncResultOffline =>
      'Hors ligne : les saisies seront envoyées au retour du réseau.';

  @override
  String get syncResultDone => 'Synchronisation terminée.';

  @override
  String clockWarning(int minutes) {
    return 'L\'heure du téléphone est incorrecte (écart de $minutes min avec le serveur). Corrigez-la dans les réglages du téléphone.';
  }

  @override
  String get opMeterReading => 'Relevé de compteur';

  @override
  String get opTransition => 'Changement de statut';

  @override
  String get opReport => 'Rapport d\'intervention';

  @override
  String get opLabor => 'Temps passé';

  @override
  String get opPhoto => 'Photo';

  @override
  String get opTask => 'Étape de gamme';

  @override
  String get opLockout => 'Consignation';

  @override
  String get opStockIssue => 'Sortie de pièce';

  @override
  String get opStockReturn => 'Retour de pièce';

  @override
  String get opWorkRequest => 'Demande d\'intervention';

  @override
  String get scanTitle => 'Scanner une machine';

  @override
  String get scanHint => 'Visez l\'étiquette QR de la machine.';

  @override
  String get manualEntry => 'Saisir le code';

  @override
  String get manualEntryHint => 'Code machine ou code QR';

  @override
  String get validate => 'Valider';

  @override
  String get qrUnknown => 'QR code inconnu.';

  @override
  String get qrUnknownOffline =>
      'Machine inconnue sur ce téléphone. Synchronisez avec le réseau puis réessayez.';

  @override
  String get cameraDenied =>
      'Accès à la caméra refusé. Autorisez-le dans les réglages du téléphone ou saisissez le code.';

  @override
  String get cameraError =>
      'Caméra indisponible. Saisissez le code de la machine.';

  @override
  String get torch => 'Lampe';

  @override
  String get equipmentTitle => 'Dossier médical';

  @override
  String get criticality => 'Criticité';

  @override
  String get area => 'Atelier / ligne';

  @override
  String get brandModel => 'Marque · modèle';

  @override
  String get serialNumber => 'N° de série';

  @override
  String get equipmentDetailsMissing =>
      'Compteurs, historique et documents seront téléchargés à la prochaine synchro.';

  @override
  String get meters => 'Compteurs';

  @override
  String get noMeters => 'Aucun compteur.';

  @override
  String get recordReading => 'Saisir un relevé';

  @override
  String readingValue(String unit) {
    return 'Valeur ($unit)';
  }

  @override
  String readingDecreasing(String previous) {
    return 'Un compteur ne recule pas : dernière valeur $previous.';
  }

  @override
  String get readingSaved => 'Relevé enregistré.';

  @override
  String lastReading(String time) {
    return 'Dernier relevé : $time';
  }

  @override
  String get save => 'Enregistrer';

  @override
  String get cancel => 'Annuler';

  @override
  String get openWorkOrders => 'OT sur cette machine';

  @override
  String get history => 'Historique récent';

  @override
  String get noHistory => 'Aucun événement récent.';

  @override
  String get historyWorkRequest => 'Demande d\'intervention';

  @override
  String get historyWorkOrder => 'Ordre de travail';

  @override
  String get historyPart => 'Pièce consommée';

  @override
  String get documents => 'Documents';

  @override
  String get noDocuments => 'Aucun document.';

  @override
  String get documentOffline =>
      'Document pas encore sur le téléphone : ouvrez-le une première fois avec le réseau.';

  @override
  String get documentOpenFailed =>
      'Aucune application pour ouvrir ce document.';

  @override
  String get compatibleParts => 'Pièces compatibles';

  @override
  String get belowMinimum => 'Sous le seuil';

  @override
  String get workOrderTitle => 'Ordre de travail';

  @override
  String get description => 'Description';

  @override
  String get plannedStart => 'Prévu le';

  @override
  String get dueAt => 'Échéance';

  @override
  String get estimated => 'Durée estimée';

  @override
  String minutes(int count) {
    return '$count min';
  }

  @override
  String get assignees => 'Intervenants';

  @override
  String get workRequest => 'Demande';

  @override
  String get preventivePlan => 'Plan préventif';

  @override
  String get downtime => 'Arrêt machine';

  @override
  String downtimeSince(String time) {
    return 'À l\'arrêt depuis $time';
  }

  @override
  String get lockout => 'Consignation';

  @override
  String get routine => 'Gamme';

  @override
  String get labor => 'Temps passés';

  @override
  String get parts => 'Pièces';

  @override
  String issued(String quantity) {
    return 'Sorti : $quantity';
  }

  @override
  String reserved(String quantity) {
    return 'Réservé : $quantity';
  }

  @override
  String get report => 'Rapport';

  @override
  String get symptom => 'Symptôme';

  @override
  String get cause => 'Cause';

  @override
  String get remedy => 'Remède';

  @override
  String get notFound => 'Introuvable sur ce téléphone.';

  @override
  String get settings => 'Réglages';

  @override
  String get language => 'Langue';

  @override
  String get languageSystem => 'Téléphone';

  @override
  String get theme => 'Thème';

  @override
  String get themeSystem => 'Auto';

  @override
  String get themeLight => 'Clair';

  @override
  String get themeDark => 'Sombre';

  @override
  String get account => 'Compte';

  @override
  String get site => 'Site';

  @override
  String get logout => 'Se déconnecter';

  @override
  String get logoutConfirmTitle => 'Se déconnecter ?';

  @override
  String get logoutConfirm => 'Les données restent sur le téléphone.';

  @override
  String logoutConfirmPending(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'Vos $count saisies en attente restent',
      one: 'Votre saisie en attente reste',
    );
    String _temp1 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'seront envoyées',
      one: 'sera envoyée',
    );
    return '$_temp0 sur le téléphone et $_temp1 à la prochaine connexion.';
  }

  @override
  String get about => 'À propos';

  @override
  String get server => 'Serveur';

  @override
  String get statusNew => 'Nouveau';

  @override
  String get statusPlanned => 'Planifié';

  @override
  String get statusInProgress => 'En cours';

  @override
  String get statusWaitingParts => 'En attente de pièce';

  @override
  String get statusDone => 'Terminé';

  @override
  String get statusClosed => 'Clôturé';

  @override
  String get statusCancelled => 'Annulé';

  @override
  String get typeCorrective => 'Correctif';

  @override
  String get typePreventive => 'Préventif';

  @override
  String get typeImprovement => 'Amélioration';

  @override
  String get typeInspection => 'Inspection';

  @override
  String get priorityCritical => 'Critique';

  @override
  String get priorityHigh => 'Haute';

  @override
  String get priorityMedium => 'Moyenne';

  @override
  String get priorityLow => 'Faible';

  @override
  String get equipmentRunning => 'En marche';

  @override
  String get equipmentDown => 'En panne';

  @override
  String get equipmentUnderMaintenance => 'En maintenance';

  @override
  String get equipmentOutOfService => 'Hors service';

  @override
  String get criticalityA => 'Critique';

  @override
  String get criticalityB => 'Importante';

  @override
  String get criticalityC => 'Secondaire';
}
