import 'package:image_picker/image_picker.dart';

/// Prise de photo (photos d'OT, preuve de consignation, étape de gamme, DI). Remplacée dans les tests.
abstract class PhotoSource {
  /// Chemin d'un JPEG temporaire, ou null si le technicien a annulé.
  Future<String?> take();
}

/// Appareil photo du téléphone. La photo est réduite à 1600 px au plus et compressée en JPEG (qualité 80)
/// par le plugin, avant d'être rangée dans le répertoire privé de l'application (ADR 0014 §8).
class CameraPhotoSource implements PhotoSource {
  final _picker = ImagePicker();

  @override
  Future<String?> take() async {
    final photo = await _picker.pickImage(
      source: ImageSource.camera,
      maxWidth: 1600,
      maxHeight: 1600,
      imageQuality: 80,
      requestFullMetadata: false,
    );
    return photo?.path;
  }
}
