import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../app/providers.dart';
import '../../app/router.dart';
import '../../core/time.dart';
import '../../data/sync/sync_service.dart';
import '../../theme.dart';
import 'labels.dart';

// Isolement bidirectionnel : LEFT-TO-RIGHT ISOLATE … POP DIRECTIONAL ISOLATE.
final _lri = String.fromCharCode(0x2066);
final _pdi = String.fromCharCode(0x2069);

/// Code, matricule ou numéro : toujours de gauche à droite, même dans une phrase en arabe (`<bdi dir="ltr">`).
class Ltr extends StatelessWidget {
  const Ltr(this.text, {super.key, this.style, this.maxLines});

  final String text;
  final TextStyle? style;
  final int? maxLines;

  @override
  Widget build(BuildContext context) => Text(
    '$_lri$text$_pdi',
    style: style,
    maxLines: maxLines,
    overflow: maxLines == null ? null : TextOverflow.ellipsis,
  );
}

enum BadgeTone { neutral, info, success, warning, danger }

/// Pastille de statut lisible en plein soleil : fond plein, texte gras.
class Badge extends StatelessWidget {
  const Badge(this.label, {super.key, this.tone = BadgeTone.neutral, this.icon});

  final String label;
  final BadgeTone tone;
  final IconData? icon;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final (background, foreground) = switch (tone) {
      BadgeTone.success => (AppTheme.ok(context), Colors.white),
      BadgeTone.warning => (AppTheme.warning(context), Colors.black),
      BadgeTone.danger => (AppTheme.danger(context), Colors.white),
      BadgeTone.info => (scheme.primary, scheme.onPrimary),
      BadgeTone.neutral => (scheme.surfaceContainerHighest, scheme.onSurface),
    };
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
      decoration: BoxDecoration(color: background, borderRadius: BorderRadius.circular(8)),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          if (icon != null) ...[Icon(icon, size: 18, color: foreground), const SizedBox(width: 4)],
          Text(label, style: TextStyle(color: foreground, fontWeight: FontWeight.w700, fontSize: 15)),
        ],
      ),
    );
  }
}

class WorkOrderStatusBadge extends StatelessWidget {
  const WorkOrderStatusBadge(this.status, {super.key});

  final String status;

  @override
  Widget build(BuildContext context) {
    final tone = switch (status) {
      'IN_PROGRESS' => BadgeTone.info,
      'WAITING_PARTS' => BadgeTone.warning,
      'DONE' || 'CLOSED' => BadgeTone.success,
      'CANCELLED' => BadgeTone.danger,
      _ => BadgeTone.neutral,
    };
    return Badge(context.l10n.workOrderStatus(status), tone: tone);
  }
}

class PriorityBadge extends StatelessWidget {
  const PriorityBadge(this.priority, {super.key});

  final String priority;

  @override
  Widget build(BuildContext context) {
    final tone = switch (priority) {
      'CRITICAL' => BadgeTone.danger,
      'HIGH' => BadgeTone.warning,
      _ => BadgeTone.neutral,
    };
    return Badge(context.l10n.priority(priority), tone: tone, icon: priority == 'CRITICAL' ? Icons.bolt : null);
  }
}

class TypeBadge extends StatelessWidget {
  const TypeBadge(this.type, {super.key});

  final String type;

  @override
  Widget build(BuildContext context) => Badge(
    context.l10n.workOrderType(type),
    icon: type == 'PREVENTIVE' ? Icons.event_repeat : Icons.build_outlined,
  );
}

/// « Bilan de santé » : vert en marche, orange en maintenance, rouge à l'arrêt.
class EquipmentStatusBadge extends StatelessWidget {
  const EquipmentStatusBadge(this.status, {super.key});

  final String status;

  @override
  Widget build(BuildContext context) {
    final tone = switch (status) {
      'RUNNING' => BadgeTone.success,
      'UNDER_MAINTENANCE' => BadgeTone.warning,
      'DOWN' => BadgeTone.danger,
      _ => BadgeTone.neutral,
    };
    return Badge(context.l10n.equipmentStatus(status), tone: tone, icon: Icons.monitor_heart_outlined);
  }
}

/// Indicateur de synchro : vert (à jour), orange (« X en attente »), rouge (échec). Ouvre l'écran Synchro.
class SyncIndicator extends ConsumerWidget {
  const SyncIndicator({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final status = ref.watch(syncStatusProvider);
    final l10n = context.l10n;
    final (color, icon, label) = switch (status.health) {
      SyncHealth.upToDate => (AppTheme.ok(context), Icons.cloud_done, l10n.syncUpToDate),
      SyncHealth.pending => (AppTheme.warning(context), Icons.cloud_upload, l10n.syncPending(status.pending)),
      SyncHealth.error => (
        AppTheme.danger(context),
        Icons.cloud_off,
        status.failed > 0 ? l10n.syncFailed(status.failed) : l10n.syncError,
      ),
    };
    final foreground = status.health == SyncHealth.pending ? Colors.black : Colors.white;
    return Semantics(
      button: true,
      label: '${l10n.syncTitle} : $label',
      excludeSemantics: true,
      child: Material(
        color: color,
        borderRadius: BorderRadius.circular(28),
        child: InkWell(
          key: const Key('sync-indicator'),
          borderRadius: BorderRadius.circular(28),
          onTap: () => context.push(Routes.sync),
          child: ConstrainedBox(
            constraints: const BoxConstraints(minHeight: AppTheme.minTouch),
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 14),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  if (status.running)
                    SizedBox.square(
                      dimension: 20,
                      child: CircularProgressIndicator(strokeWidth: 3, color: foreground),
                    )
                  else
                    Icon(icon, color: foreground),
                  const SizedBox(width: 8),
                  Text(label, style: TextStyle(color: foreground, fontWeight: FontWeight.w700, fontSize: 16)),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

/// « L'heure du téléphone est incorrecte » : écart de plus de 5 minutes avec le serveur.
class ClockWarningBanner extends ConsumerWidget {
  const ClockWarningBanner({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final status = ref.watch(syncStatusProvider);
    if (!status.clockSuspicious) return const SizedBox.shrink();
    final minutes = ref.read(clockSkewProvider).offset.inMinutes.abs();
    return MaterialBanner(
      key: const Key('clock-warning'),
      backgroundColor: AppTheme.warning(context),
      leading: const Icon(Icons.schedule, color: Colors.black, size: 32),
      content: Text(context.l10n.clockWarning(minutes),
          style: const TextStyle(color: Colors.black, fontWeight: FontWeight.w600)),
      actions: const [SizedBox.shrink()],
    );
  }
}

/// Titre de section dans une liste.
class SectionTitle extends StatelessWidget {
  const SectionTitle(this.title, {super.key, this.trailing});

  final String title;
  final Widget? trailing;

  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsetsDirectional.fromSTEB(16, 20, 16, 8),
    child: Row(
      children: [
        Expanded(child: Text(title, style: Theme.of(context).textTheme.titleLarge)),
        ?trailing,
      ],
    ),
  );
}

/// Message centré (liste vide, élément introuvable).
class EmptyState extends StatelessWidget {
  const EmptyState(this.message, {super.key, this.icon = Icons.inbox_outlined});

  final String message;
  final IconData icon;

  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsets.all(32),
    child: Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        Icon(icon, size: 56, color: Theme.of(context).colorScheme.outline),
        const SizedBox(height: 12),
        Text(message, textAlign: TextAlign.center, style: Theme.of(context).textTheme.titleMedium),
      ],
    ),
  );
}

/// Ligne « libellé : valeur » d'une fiche.
class InfoRow extends StatelessWidget {
  const InfoRow(this.label, this.value, {super.key});

  final String label;
  final Widget value;

  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
    child: Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        SizedBox(
          width: 130,
          child: Text(label, style: TextStyle(color: Theme.of(context).colorScheme.onSurfaceVariant, fontSize: 16)),
        ),
        Expanded(child: DefaultTextStyle.merge(style: const TextStyle(fontSize: 17), child: value)),
      ],
    ),
  );
}

String plannedLabel(DateTime? planned, DateTime now) {
  if (planned == null) return '';
  final sameDay = formatDate(planned) == formatDate(now);
  return sameDay ? formatTime(planned) : formatDateTime(planned);
}
