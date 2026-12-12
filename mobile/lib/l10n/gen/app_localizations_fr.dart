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

  @override
  String get actionStart => 'Démarrer l\'intervention';

  @override
  String get actionWaitingParts => 'En attente de pièce';

  @override
  String get actionResume => 'Reprendre l\'intervention';

  @override
  String get actionDone => 'Terminer';

  @override
  String get confirmDoneTitle => 'Terminer l\'OT ?';

  @override
  String get confirmDone =>
      'Le rapport, les temps et la remise en marche partent au responsable pour clôture.';

  @override
  String get confirm => 'Confirmer';

  @override
  String get missingToFinish => 'Pour terminer, il manque :';

  @override
  String get missingToStart => 'Pour démarrer, il manque :';

  @override
  String get preLockout =>
      'La consignation validée (étapes cochées et photo de preuve)';

  @override
  String get preReport =>
      'Le compte rendu, et pour un correctif la cause et le remède';

  @override
  String get preTasks => 'Toutes les étapes de la gamme';

  @override
  String get preLaborRunning => 'Arrêter le chronomètre';

  @override
  String get preLaborRequired => 'Au moins un temps passé';

  @override
  String get preRestart =>
      'L\'heure de remise en marche (entre le début de l\'arrêt et maintenant)';

  @override
  String statusSaved(String status) {
    return 'Statut enregistré : $status. Envoi dès que le réseau est là.';
  }

  @override
  String get savedOffline =>
      'Enregistré sur le téléphone. Envoi dès que le réseau est là.';

  @override
  String get notAllowedNow => 'Impossible dans l\'état actuel de l\'OT.';

  @override
  String get lockoutHint =>
      'Avant de démarrer : cochez chaque étape et photographiez les cadenas posés.';

  @override
  String get lockoutProof => 'Photo de preuve';

  @override
  String get lockoutProofTaken => 'Photo de preuve prise';

  @override
  String get lockoutValidate => 'Valider la consignation';

  @override
  String lockoutUnchecked(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count étapes à cocher',
      one: '1 étape à cocher',
    );
    return '$_temp0';
  }

  @override
  String get lockoutNoProof => 'Photo de preuve manquante';

  @override
  String get lockoutValidated => 'Consignation validée.';

  @override
  String get timer => 'Chronomètre';

  @override
  String get timerStart => 'Démarrer le chronomètre';

  @override
  String get timerStop => 'Arrêter le chronomètre';

  @override
  String get addLabor => 'Ajouter un temps';

  @override
  String get laborStart => 'Début';

  @override
  String get laborEnd => 'Fin';

  @override
  String get laborInvalid =>
      'La fin doit être après le début, et pas dans le futur.';

  @override
  String get pendingSend => 'En attente d\'envoi';

  @override
  String get measure => 'Saisir la mesure';

  @override
  String get outOfRange => 'Hors tolérance';

  @override
  String get tolerance => 'Tolérance';

  @override
  String get takePhoto => 'Prendre la photo';

  @override
  String get photoTaken => 'Photo prise';

  @override
  String get comment => 'Commentaire';

  @override
  String get routineLocked => 'La gamme se remplit pendant l\'intervention.';

  @override
  String get issuePart => 'Sortir une pièce';

  @override
  String get returnPart => 'Retourner';

  @override
  String get quantity => 'Quantité';

  @override
  String get part => 'Pièce';

  @override
  String available(String quantity) {
    return 'Disponible : $quantity';
  }

  @override
  String get overAvailable =>
      'Plus que le disponible connu : la sortie peut être refusée, le magasinier sera prévenu.';

  @override
  String returnExceeds(String issued) {
    return 'Retour supérieur aux sorties ($issued).';
  }

  @override
  String movementIssue(String quantity) {
    return 'Sortie $quantity';
  }

  @override
  String movementReturn(String quantity) {
    return 'Retour $quantity';
  }

  @override
  String get noPartsYet => 'Aucune pièce sortie.';

  @override
  String get noPartToIssue =>
      'Aucune pièce connue pour cette machine. Synchronisez avec le réseau.';

  @override
  String get actionReport => 'Compte rendu de l\'intervention';

  @override
  String get saveReport => 'Enregistrer le rapport';

  @override
  String get reportSaved => 'Rapport enregistré.';

  @override
  String get noCode => '—';

  @override
  String get restartTime => 'Remise en marche';

  @override
  String get restartNow => 'Maintenant';

  @override
  String get restartPick => 'Choisir l\'heure';

  @override
  String get restartMissing => 'Heure non saisie';

  @override
  String get photos => 'Photos et signature';

  @override
  String get photoBefore => 'Photo avant';

  @override
  String get photoAfter => 'Photo après';

  @override
  String get signature => 'Signature';

  @override
  String get signatureHint => 'Signez avec le doigt dans le cadre.';

  @override
  String get signatureClear => 'Effacer';

  @override
  String get photoSaved => 'Photo enregistrée.';

  @override
  String get signatureSaved => 'Signature enregistrée.';

  @override
  String attachmentsSent(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count fichiers envoyés',
      one: '1 fichier envoyé',
    );
    return '$_temp0';
  }

  @override
  String get cameraUnavailable => 'Appareil photo indisponible.';

  @override
  String get kindPhotoBefore => 'Avant';

  @override
  String get kindPhotoAfter => 'Après';

  @override
  String get kindSignature => 'Signature';

  @override
  String get kindLotoProof => 'Preuve de consignation';

  @override
  String get kindTaskPhoto => 'Étape de gamme';

  @override
  String get reportFailure => 'Signaler une panne';

  @override
  String get workRequestTitle => 'Demande d\'intervention';

  @override
  String get whatHappens => 'Que se passe-t-il ?';

  @override
  String get urgency => 'Urgence';

  @override
  String get machineStopped => 'Machine à l\'arrêt';

  @override
  String get symptomOptional => 'Symptôme (facultatif)';

  @override
  String get addPhoto => 'Ajouter une photo';

  @override
  String get send => 'Envoyer';

  @override
  String get workRequestSaved =>
      'DI enregistrée : envoi dès que le réseau est là.';

  @override
  String photosCount(int count) {
    return '$count/5 photos';
  }

  @override
  String get errorLockout =>
      'Consignation incomplète : étapes à cocher ou photo de preuve manquante.';

  @override
  String get errorPrecondition =>
      'Condition non remplie sur le serveur pour ce changement de statut.';

  @override
  String get errorNotEditable =>
      'L\'OT n\'est plus modifiable dans son état actuel.';

  @override
  String get errorReturnExceeds => 'Retour supérieur aux sorties de l\'OT.';

  @override
  String get errorInvalidTime =>
      'Heure refusée : vérifiez l\'heure du téléphone.';

  @override
  String get errorFileMissing =>
      'Fichier de la photo introuvable sur le téléphone.';

  @override
  String get notifications => 'Notifications';

  @override
  String get pushEnabled => 'Activées : vous êtes prévenu des OT affectés.';

  @override
  String get pushDisabled =>
      'Non configurées sur cette version de l\'application.';

  @override
  String get pushChannelUrgent => 'OT urgents';

  @override
  String get pushChannelDefault => 'OT affectés';

  @override
  String get removedFromWorkOrder =>
      'Vous avez été retiré de cet OT. Vos saisies faites avant le retrait sont transmises au responsable ; les autres ne seront pas acceptées.';

  @override
  String conflictPending(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          '$count saisies attendent la décision du responsable (conflits de synchronisation).',
      one: 'Une saisie attend la décision du responsable (conflit de synchronisation).',
    );
    return '$_temp0';
  }

  @override
  String get errorRemovedFromWorkOrder =>
      'Retiré de cet OT : saisie faite après le retrait, refusée par le serveur.';
}
