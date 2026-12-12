// GENERATED CODE - DO NOT MODIFY BY HAND

part of 'database.dart';

// ignore_for_file: type=lint
class $LocalUsersTable extends LocalUsers
    with TableInfo<$LocalUsersTable, LocalUser> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $LocalUsersTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _emailMeta = const VerificationMeta('email');
  @override
  late final GeneratedColumn<String> email = GeneratedColumn<String>(
    'email',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _firstNameMeta = const VerificationMeta(
    'firstName',
  );
  @override
  late final GeneratedColumn<String> firstName = GeneratedColumn<String>(
    'first_name',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _lastNameMeta = const VerificationMeta(
    'lastName',
  );
  @override
  late final GeneratedColumn<String> lastName = GeneratedColumn<String>(
    'last_name',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _siteIdMeta = const VerificationMeta('siteId');
  @override
  late final GeneratedColumn<String> siteId = GeneratedColumn<String>(
    'site_id',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _siteCodeMeta = const VerificationMeta(
    'siteCode',
  );
  @override
  late final GeneratedColumn<String> siteCode = GeneratedColumn<String>(
    'site_code',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _siteNameMeta = const VerificationMeta(
    'siteName',
  );
  @override
  late final GeneratedColumn<String> siteName = GeneratedColumn<String>(
    'site_name',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _rolesJsonMeta = const VerificationMeta(
    'rolesJson',
  );
  @override
  late final GeneratedColumn<String> rolesJson = GeneratedColumn<String>(
    'roles_json',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _permissionsJsonMeta = const VerificationMeta(
    'permissionsJson',
  );
  @override
  late final GeneratedColumn<String> permissionsJson = GeneratedColumn<String>(
    'permissions_json',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _preferredLanguageMeta = const VerificationMeta(
    'preferredLanguage',
  );
  @override
  late final GeneratedColumn<String> preferredLanguage =
      GeneratedColumn<String>(
        'preferred_language',
        aliasedName,
        false,
        type: DriftSqlType.string,
        requiredDuringInsert: false,
        defaultValue: const Constant('fr'),
      );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    email,
    firstName,
    lastName,
    siteId,
    siteCode,
    siteName,
    rolesJson,
    permissionsJson,
    preferredLanguage,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'local_users';
  @override
  VerificationContext validateIntegrity(
    Insertable<LocalUser> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('email')) {
      context.handle(
        _emailMeta,
        email.isAcceptableOrUnknown(data['email']!, _emailMeta),
      );
    } else if (isInserting) {
      context.missing(_emailMeta);
    }
    if (data.containsKey('first_name')) {
      context.handle(
        _firstNameMeta,
        firstName.isAcceptableOrUnknown(data['first_name']!, _firstNameMeta),
      );
    } else if (isInserting) {
      context.missing(_firstNameMeta);
    }
    if (data.containsKey('last_name')) {
      context.handle(
        _lastNameMeta,
        lastName.isAcceptableOrUnknown(data['last_name']!, _lastNameMeta),
      );
    } else if (isInserting) {
      context.missing(_lastNameMeta);
    }
    if (data.containsKey('site_id')) {
      context.handle(
        _siteIdMeta,
        siteId.isAcceptableOrUnknown(data['site_id']!, _siteIdMeta),
      );
    }
    if (data.containsKey('site_code')) {
      context.handle(
        _siteCodeMeta,
        siteCode.isAcceptableOrUnknown(data['site_code']!, _siteCodeMeta),
      );
    }
    if (data.containsKey('site_name')) {
      context.handle(
        _siteNameMeta,
        siteName.isAcceptableOrUnknown(data['site_name']!, _siteNameMeta),
      );
    }
    if (data.containsKey('roles_json')) {
      context.handle(
        _rolesJsonMeta,
        rolesJson.isAcceptableOrUnknown(data['roles_json']!, _rolesJsonMeta),
      );
    } else if (isInserting) {
      context.missing(_rolesJsonMeta);
    }
    if (data.containsKey('permissions_json')) {
      context.handle(
        _permissionsJsonMeta,
        permissionsJson.isAcceptableOrUnknown(
          data['permissions_json']!,
          _permissionsJsonMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_permissionsJsonMeta);
    }
    if (data.containsKey('preferred_language')) {
      context.handle(
        _preferredLanguageMeta,
        preferredLanguage.isAcceptableOrUnknown(
          data['preferred_language']!,
          _preferredLanguageMeta,
        ),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  LocalUser map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return LocalUser(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      email: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}email'],
      )!,
      firstName: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}first_name'],
      )!,
      lastName: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}last_name'],
      )!,
      siteId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}site_id'],
      ),
      siteCode: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}site_code'],
      ),
      siteName: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}site_name'],
      ),
      rolesJson: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}roles_json'],
      )!,
      permissionsJson: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}permissions_json'],
      )!,
      preferredLanguage: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}preferred_language'],
      )!,
    );
  }

  @override
  $LocalUsersTable createAlias(String alias) {
    return $LocalUsersTable(attachedDatabase, alias);
  }
}

class LocalUser extends DataClass implements Insertable<LocalUser> {
  final String id;
  final String email;
  final String firstName;
  final String lastName;
  final String? siteId;
  final String? siteCode;
  final String? siteName;
  final String rolesJson;
  final String permissionsJson;
  final String preferredLanguage;
  const LocalUser({
    required this.id,
    required this.email,
    required this.firstName,
    required this.lastName,
    this.siteId,
    this.siteCode,
    this.siteName,
    required this.rolesJson,
    required this.permissionsJson,
    required this.preferredLanguage,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['email'] = Variable<String>(email);
    map['first_name'] = Variable<String>(firstName);
    map['last_name'] = Variable<String>(lastName);
    if (!nullToAbsent || siteId != null) {
      map['site_id'] = Variable<String>(siteId);
    }
    if (!nullToAbsent || siteCode != null) {
      map['site_code'] = Variable<String>(siteCode);
    }
    if (!nullToAbsent || siteName != null) {
      map['site_name'] = Variable<String>(siteName);
    }
    map['roles_json'] = Variable<String>(rolesJson);
    map['permissions_json'] = Variable<String>(permissionsJson);
    map['preferred_language'] = Variable<String>(preferredLanguage);
    return map;
  }

  LocalUsersCompanion toCompanion(bool nullToAbsent) {
    return LocalUsersCompanion(
      id: Value(id),
      email: Value(email),
      firstName: Value(firstName),
      lastName: Value(lastName),
      siteId: siteId == null && nullToAbsent
          ? const Value.absent()
          : Value(siteId),
      siteCode: siteCode == null && nullToAbsent
          ? const Value.absent()
          : Value(siteCode),
      siteName: siteName == null && nullToAbsent
          ? const Value.absent()
          : Value(siteName),
      rolesJson: Value(rolesJson),
      permissionsJson: Value(permissionsJson),
      preferredLanguage: Value(preferredLanguage),
    );
  }

  factory LocalUser.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return LocalUser(
      id: serializer.fromJson<String>(json['id']),
      email: serializer.fromJson<String>(json['email']),
      firstName: serializer.fromJson<String>(json['firstName']),
      lastName: serializer.fromJson<String>(json['lastName']),
      siteId: serializer.fromJson<String?>(json['siteId']),
      siteCode: serializer.fromJson<String?>(json['siteCode']),
      siteName: serializer.fromJson<String?>(json['siteName']),
      rolesJson: serializer.fromJson<String>(json['rolesJson']),
      permissionsJson: serializer.fromJson<String>(json['permissionsJson']),
      preferredLanguage: serializer.fromJson<String>(json['preferredLanguage']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'email': serializer.toJson<String>(email),
      'firstName': serializer.toJson<String>(firstName),
      'lastName': serializer.toJson<String>(lastName),
      'siteId': serializer.toJson<String?>(siteId),
      'siteCode': serializer.toJson<String?>(siteCode),
      'siteName': serializer.toJson<String?>(siteName),
      'rolesJson': serializer.toJson<String>(rolesJson),
      'permissionsJson': serializer.toJson<String>(permissionsJson),
      'preferredLanguage': serializer.toJson<String>(preferredLanguage),
    };
  }

  LocalUser copyWith({
    String? id,
    String? email,
    String? firstName,
    String? lastName,
    Value<String?> siteId = const Value.absent(),
    Value<String?> siteCode = const Value.absent(),
    Value<String?> siteName = const Value.absent(),
    String? rolesJson,
    String? permissionsJson,
    String? preferredLanguage,
  }) => LocalUser(
    id: id ?? this.id,
    email: email ?? this.email,
    firstName: firstName ?? this.firstName,
    lastName: lastName ?? this.lastName,
    siteId: siteId.present ? siteId.value : this.siteId,
    siteCode: siteCode.present ? siteCode.value : this.siteCode,
    siteName: siteName.present ? siteName.value : this.siteName,
    rolesJson: rolesJson ?? this.rolesJson,
    permissionsJson: permissionsJson ?? this.permissionsJson,
    preferredLanguage: preferredLanguage ?? this.preferredLanguage,
  );
  LocalUser copyWithCompanion(LocalUsersCompanion data) {
    return LocalUser(
      id: data.id.present ? data.id.value : this.id,
      email: data.email.present ? data.email.value : this.email,
      firstName: data.firstName.present ? data.firstName.value : this.firstName,
      lastName: data.lastName.present ? data.lastName.value : this.lastName,
      siteId: data.siteId.present ? data.siteId.value : this.siteId,
      siteCode: data.siteCode.present ? data.siteCode.value : this.siteCode,
      siteName: data.siteName.present ? data.siteName.value : this.siteName,
      rolesJson: data.rolesJson.present ? data.rolesJson.value : this.rolesJson,
      permissionsJson: data.permissionsJson.present
          ? data.permissionsJson.value
          : this.permissionsJson,
      preferredLanguage: data.preferredLanguage.present
          ? data.preferredLanguage.value
          : this.preferredLanguage,
    );
  }

  @override
  String toString() {
    return (StringBuffer('LocalUser(')
          ..write('id: $id, ')
          ..write('email: $email, ')
          ..write('firstName: $firstName, ')
          ..write('lastName: $lastName, ')
          ..write('siteId: $siteId, ')
          ..write('siteCode: $siteCode, ')
          ..write('siteName: $siteName, ')
          ..write('rolesJson: $rolesJson, ')
          ..write('permissionsJson: $permissionsJson, ')
          ..write('preferredLanguage: $preferredLanguage')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
    id,
    email,
    firstName,
    lastName,
    siteId,
    siteCode,
    siteName,
    rolesJson,
    permissionsJson,
    preferredLanguage,
  );
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is LocalUser &&
          other.id == this.id &&
          other.email == this.email &&
          other.firstName == this.firstName &&
          other.lastName == this.lastName &&
          other.siteId == this.siteId &&
          other.siteCode == this.siteCode &&
          other.siteName == this.siteName &&
          other.rolesJson == this.rolesJson &&
          other.permissionsJson == this.permissionsJson &&
          other.preferredLanguage == this.preferredLanguage);
}

class LocalUsersCompanion extends UpdateCompanion<LocalUser> {
  final Value<String> id;
  final Value<String> email;
  final Value<String> firstName;
  final Value<String> lastName;
  final Value<String?> siteId;
  final Value<String?> siteCode;
  final Value<String?> siteName;
  final Value<String> rolesJson;
  final Value<String> permissionsJson;
  final Value<String> preferredLanguage;
  final Value<int> rowid;
  const LocalUsersCompanion({
    this.id = const Value.absent(),
    this.email = const Value.absent(),
    this.firstName = const Value.absent(),
    this.lastName = const Value.absent(),
    this.siteId = const Value.absent(),
    this.siteCode = const Value.absent(),
    this.siteName = const Value.absent(),
    this.rolesJson = const Value.absent(),
    this.permissionsJson = const Value.absent(),
    this.preferredLanguage = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  LocalUsersCompanion.insert({
    required String id,
    required String email,
    required String firstName,
    required String lastName,
    this.siteId = const Value.absent(),
    this.siteCode = const Value.absent(),
    this.siteName = const Value.absent(),
    required String rolesJson,
    required String permissionsJson,
    this.preferredLanguage = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       email = Value(email),
       firstName = Value(firstName),
       lastName = Value(lastName),
       rolesJson = Value(rolesJson),
       permissionsJson = Value(permissionsJson);
  static Insertable<LocalUser> custom({
    Expression<String>? id,
    Expression<String>? email,
    Expression<String>? firstName,
    Expression<String>? lastName,
    Expression<String>? siteId,
    Expression<String>? siteCode,
    Expression<String>? siteName,
    Expression<String>? rolesJson,
    Expression<String>? permissionsJson,
    Expression<String>? preferredLanguage,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (email != null) 'email': email,
      if (firstName != null) 'first_name': firstName,
      if (lastName != null) 'last_name': lastName,
      if (siteId != null) 'site_id': siteId,
      if (siteCode != null) 'site_code': siteCode,
      if (siteName != null) 'site_name': siteName,
      if (rolesJson != null) 'roles_json': rolesJson,
      if (permissionsJson != null) 'permissions_json': permissionsJson,
      if (preferredLanguage != null) 'preferred_language': preferredLanguage,
      if (rowid != null) 'rowid': rowid,
    });
  }

  LocalUsersCompanion copyWith({
    Value<String>? id,
    Value<String>? email,
    Value<String>? firstName,
    Value<String>? lastName,
    Value<String?>? siteId,
    Value<String?>? siteCode,
    Value<String?>? siteName,
    Value<String>? rolesJson,
    Value<String>? permissionsJson,
    Value<String>? preferredLanguage,
    Value<int>? rowid,
  }) {
    return LocalUsersCompanion(
      id: id ?? this.id,
      email: email ?? this.email,
      firstName: firstName ?? this.firstName,
      lastName: lastName ?? this.lastName,
      siteId: siteId ?? this.siteId,
      siteCode: siteCode ?? this.siteCode,
      siteName: siteName ?? this.siteName,
      rolesJson: rolesJson ?? this.rolesJson,
      permissionsJson: permissionsJson ?? this.permissionsJson,
      preferredLanguage: preferredLanguage ?? this.preferredLanguage,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (email.present) {
      map['email'] = Variable<String>(email.value);
    }
    if (firstName.present) {
      map['first_name'] = Variable<String>(firstName.value);
    }
    if (lastName.present) {
      map['last_name'] = Variable<String>(lastName.value);
    }
    if (siteId.present) {
      map['site_id'] = Variable<String>(siteId.value);
    }
    if (siteCode.present) {
      map['site_code'] = Variable<String>(siteCode.value);
    }
    if (siteName.present) {
      map['site_name'] = Variable<String>(siteName.value);
    }
    if (rolesJson.present) {
      map['roles_json'] = Variable<String>(rolesJson.value);
    }
    if (permissionsJson.present) {
      map['permissions_json'] = Variable<String>(permissionsJson.value);
    }
    if (preferredLanguage.present) {
      map['preferred_language'] = Variable<String>(preferredLanguage.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('LocalUsersCompanion(')
          ..write('id: $id, ')
          ..write('email: $email, ')
          ..write('firstName: $firstName, ')
          ..write('lastName: $lastName, ')
          ..write('siteId: $siteId, ')
          ..write('siteCode: $siteCode, ')
          ..write('siteName: $siteName, ')
          ..write('rolesJson: $rolesJson, ')
          ..write('permissionsJson: $permissionsJson, ')
          ..write('preferredLanguage: $preferredLanguage, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $SyncStateEntriesTable extends SyncStateEntries
    with TableInfo<$SyncStateEntriesTable, SyncStateEntry> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $SyncStateEntriesTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _keyMeta = const VerificationMeta('key');
  @override
  late final GeneratedColumn<String> key = GeneratedColumn<String>(
    'key',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _valueMeta = const VerificationMeta('value');
  @override
  late final GeneratedColumn<String> value = GeneratedColumn<String>(
    'value',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  @override
  List<GeneratedColumn> get $columns => [key, value];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'sync_state_entries';
  @override
  VerificationContext validateIntegrity(
    Insertable<SyncStateEntry> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('key')) {
      context.handle(
        _keyMeta,
        key.isAcceptableOrUnknown(data['key']!, _keyMeta),
      );
    } else if (isInserting) {
      context.missing(_keyMeta);
    }
    if (data.containsKey('value')) {
      context.handle(
        _valueMeta,
        value.isAcceptableOrUnknown(data['value']!, _valueMeta),
      );
    } else if (isInserting) {
      context.missing(_valueMeta);
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {key};
  @override
  SyncStateEntry map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return SyncStateEntry(
      key: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}key'],
      )!,
      value: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}value'],
      )!,
    );
  }

  @override
  $SyncStateEntriesTable createAlias(String alias) {
    return $SyncStateEntriesTable(attachedDatabase, alias);
  }
}

class SyncStateEntry extends DataClass implements Insertable<SyncStateEntry> {
  final String key;
  final String value;
  const SyncStateEntry({required this.key, required this.value});
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['key'] = Variable<String>(key);
    map['value'] = Variable<String>(value);
    return map;
  }

  SyncStateEntriesCompanion toCompanion(bool nullToAbsent) {
    return SyncStateEntriesCompanion(key: Value(key), value: Value(value));
  }

  factory SyncStateEntry.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return SyncStateEntry(
      key: serializer.fromJson<String>(json['key']),
      value: serializer.fromJson<String>(json['value']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'key': serializer.toJson<String>(key),
      'value': serializer.toJson<String>(value),
    };
  }

  SyncStateEntry copyWith({String? key, String? value}) =>
      SyncStateEntry(key: key ?? this.key, value: value ?? this.value);
  SyncStateEntry copyWithCompanion(SyncStateEntriesCompanion data) {
    return SyncStateEntry(
      key: data.key.present ? data.key.value : this.key,
      value: data.value.present ? data.value.value : this.value,
    );
  }

  @override
  String toString() {
    return (StringBuffer('SyncStateEntry(')
          ..write('key: $key, ')
          ..write('value: $value')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(key, value);
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is SyncStateEntry &&
          other.key == this.key &&
          other.value == this.value);
}

class SyncStateEntriesCompanion extends UpdateCompanion<SyncStateEntry> {
  final Value<String> key;
  final Value<String> value;
  final Value<int> rowid;
  const SyncStateEntriesCompanion({
    this.key = const Value.absent(),
    this.value = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  SyncStateEntriesCompanion.insert({
    required String key,
    required String value,
    this.rowid = const Value.absent(),
  }) : key = Value(key),
       value = Value(value);
  static Insertable<SyncStateEntry> custom({
    Expression<String>? key,
    Expression<String>? value,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (key != null) 'key': key,
      if (value != null) 'value': value,
      if (rowid != null) 'rowid': rowid,
    });
  }

  SyncStateEntriesCompanion copyWith({
    Value<String>? key,
    Value<String>? value,
    Value<int>? rowid,
  }) {
    return SyncStateEntriesCompanion(
      key: key ?? this.key,
      value: value ?? this.value,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (key.present) {
      map['key'] = Variable<String>(key.value);
    }
    if (value.present) {
      map['value'] = Variable<String>(value.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('SyncStateEntriesCompanion(')
          ..write('key: $key, ')
          ..write('value: $value, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $EquipmentItemsTable extends EquipmentItems
    with TableInfo<$EquipmentItemsTable, EquipmentItem> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $EquipmentItemsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _codeMeta = const VerificationMeta('code');
  @override
  late final GeneratedColumn<String> code = GeneratedColumn<String>(
    'code',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _nameMeta = const VerificationMeta('name');
  @override
  late final GeneratedColumn<String> name = GeneratedColumn<String>(
    'name',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _familyMeta = const VerificationMeta('family');
  @override
  late final GeneratedColumn<String> family = GeneratedColumn<String>(
    'family',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _criticalityMeta = const VerificationMeta(
    'criticality',
  );
  @override
  late final GeneratedColumn<String> criticality = GeneratedColumn<String>(
    'criticality',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _statusMeta = const VerificationMeta('status');
  @override
  late final GeneratedColumn<String> status = GeneratedColumn<String>(
    'status',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _siteIdMeta = const VerificationMeta('siteId');
  @override
  late final GeneratedColumn<String> siteId = GeneratedColumn<String>(
    'site_id',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _siteCodeMeta = const VerificationMeta(
    'siteCode',
  );
  @override
  late final GeneratedColumn<String> siteCode = GeneratedColumn<String>(
    'site_code',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _areaNameMeta = const VerificationMeta(
    'areaName',
  );
  @override
  late final GeneratedColumn<String> areaName = GeneratedColumn<String>(
    'area_name',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _parentIdMeta = const VerificationMeta(
    'parentId',
  );
  @override
  late final GeneratedColumn<String> parentId = GeneratedColumn<String>(
    'parent_id',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _brandMeta = const VerificationMeta('brand');
  @override
  late final GeneratedColumn<String> brand = GeneratedColumn<String>(
    'brand',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _modelMeta = const VerificationMeta('model');
  @override
  late final GeneratedColumn<String> model = GeneratedColumn<String>(
    'model',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _serialNumberMeta = const VerificationMeta(
    'serialNumber',
  );
  @override
  late final GeneratedColumn<String> serialNumber = GeneratedColumn<String>(
    'serial_number',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _qrTokenMeta = const VerificationMeta(
    'qrToken',
  );
  @override
  late final GeneratedColumn<String> qrToken = GeneratedColumn<String>(
    'qr_token',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
    defaultConstraints: GeneratedColumn.constraintIsAlways('UNIQUE'),
  );
  static const VerificationMeta _serverVersionMeta = const VerificationMeta(
    'serverVersion',
  );
  @override
  late final GeneratedColumn<int> serverVersion = GeneratedColumn<int>(
    'server_version',
    aliasedName,
    true,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _detailsSyncedAtMeta = const VerificationMeta(
    'detailsSyncedAt',
  );
  @override
  late final GeneratedColumn<DateTime> detailsSyncedAt =
      GeneratedColumn<DateTime>(
        'details_synced_at',
        aliasedName,
        true,
        type: DriftSqlType.dateTime,
        requiredDuringInsert: false,
      );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    code,
    name,
    family,
    criticality,
    status,
    siteId,
    siteCode,
    areaName,
    parentId,
    brand,
    model,
    serialNumber,
    qrToken,
    serverVersion,
    detailsSyncedAt,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'equipment_items';
  @override
  VerificationContext validateIntegrity(
    Insertable<EquipmentItem> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('code')) {
      context.handle(
        _codeMeta,
        code.isAcceptableOrUnknown(data['code']!, _codeMeta),
      );
    } else if (isInserting) {
      context.missing(_codeMeta);
    }
    if (data.containsKey('name')) {
      context.handle(
        _nameMeta,
        name.isAcceptableOrUnknown(data['name']!, _nameMeta),
      );
    } else if (isInserting) {
      context.missing(_nameMeta);
    }
    if (data.containsKey('family')) {
      context.handle(
        _familyMeta,
        family.isAcceptableOrUnknown(data['family']!, _familyMeta),
      );
    }
    if (data.containsKey('criticality')) {
      context.handle(
        _criticalityMeta,
        criticality.isAcceptableOrUnknown(
          data['criticality']!,
          _criticalityMeta,
        ),
      );
    }
    if (data.containsKey('status')) {
      context.handle(
        _statusMeta,
        status.isAcceptableOrUnknown(data['status']!, _statusMeta),
      );
    } else if (isInserting) {
      context.missing(_statusMeta);
    }
    if (data.containsKey('site_id')) {
      context.handle(
        _siteIdMeta,
        siteId.isAcceptableOrUnknown(data['site_id']!, _siteIdMeta),
      );
    }
    if (data.containsKey('site_code')) {
      context.handle(
        _siteCodeMeta,
        siteCode.isAcceptableOrUnknown(data['site_code']!, _siteCodeMeta),
      );
    }
    if (data.containsKey('area_name')) {
      context.handle(
        _areaNameMeta,
        areaName.isAcceptableOrUnknown(data['area_name']!, _areaNameMeta),
      );
    }
    if (data.containsKey('parent_id')) {
      context.handle(
        _parentIdMeta,
        parentId.isAcceptableOrUnknown(data['parent_id']!, _parentIdMeta),
      );
    }
    if (data.containsKey('brand')) {
      context.handle(
        _brandMeta,
        brand.isAcceptableOrUnknown(data['brand']!, _brandMeta),
      );
    }
    if (data.containsKey('model')) {
      context.handle(
        _modelMeta,
        model.isAcceptableOrUnknown(data['model']!, _modelMeta),
      );
    }
    if (data.containsKey('serial_number')) {
      context.handle(
        _serialNumberMeta,
        serialNumber.isAcceptableOrUnknown(
          data['serial_number']!,
          _serialNumberMeta,
        ),
      );
    }
    if (data.containsKey('qr_token')) {
      context.handle(
        _qrTokenMeta,
        qrToken.isAcceptableOrUnknown(data['qr_token']!, _qrTokenMeta),
      );
    }
    if (data.containsKey('server_version')) {
      context.handle(
        _serverVersionMeta,
        serverVersion.isAcceptableOrUnknown(
          data['server_version']!,
          _serverVersionMeta,
        ),
      );
    }
    if (data.containsKey('details_synced_at')) {
      context.handle(
        _detailsSyncedAtMeta,
        detailsSyncedAt.isAcceptableOrUnknown(
          data['details_synced_at']!,
          _detailsSyncedAtMeta,
        ),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  EquipmentItem map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return EquipmentItem(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      code: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}code'],
      )!,
      name: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}name'],
      )!,
      family: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}family'],
      ),
      criticality: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}criticality'],
      ),
      status: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}status'],
      )!,
      siteId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}site_id'],
      ),
      siteCode: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}site_code'],
      ),
      areaName: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}area_name'],
      ),
      parentId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}parent_id'],
      ),
      brand: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}brand'],
      ),
      model: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}model'],
      ),
      serialNumber: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}serial_number'],
      ),
      qrToken: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}qr_token'],
      ),
      serverVersion: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}server_version'],
      ),
      detailsSyncedAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}details_synced_at'],
      ),
    );
  }

  @override
  $EquipmentItemsTable createAlias(String alias) {
    return $EquipmentItemsTable(attachedDatabase, alias);
  }
}

class EquipmentItem extends DataClass implements Insertable<EquipmentItem> {
  final String id;
  final String code;
  final String name;
  final String? family;
  final String? criticality;
  final String status;
  final String? siteId;
  final String? siteCode;
  final String? areaName;
  final String? parentId;
  final String? brand;
  final String? model;
  final String? serialNumber;

  /// Jeton du QR code (ADR 0006) : un scan est résolu ici, sans réseau (ENF-11).
  final String? qrToken;
  final int? serverVersion;

  /// Compteurs, historique, documents et pièces téléchargés (machines des OT ouverts ou scannées en ligne).
  final DateTime? detailsSyncedAt;
  const EquipmentItem({
    required this.id,
    required this.code,
    required this.name,
    this.family,
    this.criticality,
    required this.status,
    this.siteId,
    this.siteCode,
    this.areaName,
    this.parentId,
    this.brand,
    this.model,
    this.serialNumber,
    this.qrToken,
    this.serverVersion,
    this.detailsSyncedAt,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['code'] = Variable<String>(code);
    map['name'] = Variable<String>(name);
    if (!nullToAbsent || family != null) {
      map['family'] = Variable<String>(family);
    }
    if (!nullToAbsent || criticality != null) {
      map['criticality'] = Variable<String>(criticality);
    }
    map['status'] = Variable<String>(status);
    if (!nullToAbsent || siteId != null) {
      map['site_id'] = Variable<String>(siteId);
    }
    if (!nullToAbsent || siteCode != null) {
      map['site_code'] = Variable<String>(siteCode);
    }
    if (!nullToAbsent || areaName != null) {
      map['area_name'] = Variable<String>(areaName);
    }
    if (!nullToAbsent || parentId != null) {
      map['parent_id'] = Variable<String>(parentId);
    }
    if (!nullToAbsent || brand != null) {
      map['brand'] = Variable<String>(brand);
    }
    if (!nullToAbsent || model != null) {
      map['model'] = Variable<String>(model);
    }
    if (!nullToAbsent || serialNumber != null) {
      map['serial_number'] = Variable<String>(serialNumber);
    }
    if (!nullToAbsent || qrToken != null) {
      map['qr_token'] = Variable<String>(qrToken);
    }
    if (!nullToAbsent || serverVersion != null) {
      map['server_version'] = Variable<int>(serverVersion);
    }
    if (!nullToAbsent || detailsSyncedAt != null) {
      map['details_synced_at'] = Variable<DateTime>(detailsSyncedAt);
    }
    return map;
  }

  EquipmentItemsCompanion toCompanion(bool nullToAbsent) {
    return EquipmentItemsCompanion(
      id: Value(id),
      code: Value(code),
      name: Value(name),
      family: family == null && nullToAbsent
          ? const Value.absent()
          : Value(family),
      criticality: criticality == null && nullToAbsent
          ? const Value.absent()
          : Value(criticality),
      status: Value(status),
      siteId: siteId == null && nullToAbsent
          ? const Value.absent()
          : Value(siteId),
      siteCode: siteCode == null && nullToAbsent
          ? const Value.absent()
          : Value(siteCode),
      areaName: areaName == null && nullToAbsent
          ? const Value.absent()
          : Value(areaName),
      parentId: parentId == null && nullToAbsent
          ? const Value.absent()
          : Value(parentId),
      brand: brand == null && nullToAbsent
          ? const Value.absent()
          : Value(brand),
      model: model == null && nullToAbsent
          ? const Value.absent()
          : Value(model),
      serialNumber: serialNumber == null && nullToAbsent
          ? const Value.absent()
          : Value(serialNumber),
      qrToken: qrToken == null && nullToAbsent
          ? const Value.absent()
          : Value(qrToken),
      serverVersion: serverVersion == null && nullToAbsent
          ? const Value.absent()
          : Value(serverVersion),
      detailsSyncedAt: detailsSyncedAt == null && nullToAbsent
          ? const Value.absent()
          : Value(detailsSyncedAt),
    );
  }

  factory EquipmentItem.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return EquipmentItem(
      id: serializer.fromJson<String>(json['id']),
      code: serializer.fromJson<String>(json['code']),
      name: serializer.fromJson<String>(json['name']),
      family: serializer.fromJson<String?>(json['family']),
      criticality: serializer.fromJson<String?>(json['criticality']),
      status: serializer.fromJson<String>(json['status']),
      siteId: serializer.fromJson<String?>(json['siteId']),
      siteCode: serializer.fromJson<String?>(json['siteCode']),
      areaName: serializer.fromJson<String?>(json['areaName']),
      parentId: serializer.fromJson<String?>(json['parentId']),
      brand: serializer.fromJson<String?>(json['brand']),
      model: serializer.fromJson<String?>(json['model']),
      serialNumber: serializer.fromJson<String?>(json['serialNumber']),
      qrToken: serializer.fromJson<String?>(json['qrToken']),
      serverVersion: serializer.fromJson<int?>(json['serverVersion']),
      detailsSyncedAt: serializer.fromJson<DateTime?>(json['detailsSyncedAt']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'code': serializer.toJson<String>(code),
      'name': serializer.toJson<String>(name),
      'family': serializer.toJson<String?>(family),
      'criticality': serializer.toJson<String?>(criticality),
      'status': serializer.toJson<String>(status),
      'siteId': serializer.toJson<String?>(siteId),
      'siteCode': serializer.toJson<String?>(siteCode),
      'areaName': serializer.toJson<String?>(areaName),
      'parentId': serializer.toJson<String?>(parentId),
      'brand': serializer.toJson<String?>(brand),
      'model': serializer.toJson<String?>(model),
      'serialNumber': serializer.toJson<String?>(serialNumber),
      'qrToken': serializer.toJson<String?>(qrToken),
      'serverVersion': serializer.toJson<int?>(serverVersion),
      'detailsSyncedAt': serializer.toJson<DateTime?>(detailsSyncedAt),
    };
  }

  EquipmentItem copyWith({
    String? id,
    String? code,
    String? name,
    Value<String?> family = const Value.absent(),
    Value<String?> criticality = const Value.absent(),
    String? status,
    Value<String?> siteId = const Value.absent(),
    Value<String?> siteCode = const Value.absent(),
    Value<String?> areaName = const Value.absent(),
    Value<String?> parentId = const Value.absent(),
    Value<String?> brand = const Value.absent(),
    Value<String?> model = const Value.absent(),
    Value<String?> serialNumber = const Value.absent(),
    Value<String?> qrToken = const Value.absent(),
    Value<int?> serverVersion = const Value.absent(),
    Value<DateTime?> detailsSyncedAt = const Value.absent(),
  }) => EquipmentItem(
    id: id ?? this.id,
    code: code ?? this.code,
    name: name ?? this.name,
    family: family.present ? family.value : this.family,
    criticality: criticality.present ? criticality.value : this.criticality,
    status: status ?? this.status,
    siteId: siteId.present ? siteId.value : this.siteId,
    siteCode: siteCode.present ? siteCode.value : this.siteCode,
    areaName: areaName.present ? areaName.value : this.areaName,
    parentId: parentId.present ? parentId.value : this.parentId,
    brand: brand.present ? brand.value : this.brand,
    model: model.present ? model.value : this.model,
    serialNumber: serialNumber.present ? serialNumber.value : this.serialNumber,
    qrToken: qrToken.present ? qrToken.value : this.qrToken,
    serverVersion: serverVersion.present
        ? serverVersion.value
        : this.serverVersion,
    detailsSyncedAt: detailsSyncedAt.present
        ? detailsSyncedAt.value
        : this.detailsSyncedAt,
  );
  EquipmentItem copyWithCompanion(EquipmentItemsCompanion data) {
    return EquipmentItem(
      id: data.id.present ? data.id.value : this.id,
      code: data.code.present ? data.code.value : this.code,
      name: data.name.present ? data.name.value : this.name,
      family: data.family.present ? data.family.value : this.family,
      criticality: data.criticality.present
          ? data.criticality.value
          : this.criticality,
      status: data.status.present ? data.status.value : this.status,
      siteId: data.siteId.present ? data.siteId.value : this.siteId,
      siteCode: data.siteCode.present ? data.siteCode.value : this.siteCode,
      areaName: data.areaName.present ? data.areaName.value : this.areaName,
      parentId: data.parentId.present ? data.parentId.value : this.parentId,
      brand: data.brand.present ? data.brand.value : this.brand,
      model: data.model.present ? data.model.value : this.model,
      serialNumber: data.serialNumber.present
          ? data.serialNumber.value
          : this.serialNumber,
      qrToken: data.qrToken.present ? data.qrToken.value : this.qrToken,
      serverVersion: data.serverVersion.present
          ? data.serverVersion.value
          : this.serverVersion,
      detailsSyncedAt: data.detailsSyncedAt.present
          ? data.detailsSyncedAt.value
          : this.detailsSyncedAt,
    );
  }

  @override
  String toString() {
    return (StringBuffer('EquipmentItem(')
          ..write('id: $id, ')
          ..write('code: $code, ')
          ..write('name: $name, ')
          ..write('family: $family, ')
          ..write('criticality: $criticality, ')
          ..write('status: $status, ')
          ..write('siteId: $siteId, ')
          ..write('siteCode: $siteCode, ')
          ..write('areaName: $areaName, ')
          ..write('parentId: $parentId, ')
          ..write('brand: $brand, ')
          ..write('model: $model, ')
          ..write('serialNumber: $serialNumber, ')
          ..write('qrToken: $qrToken, ')
          ..write('serverVersion: $serverVersion, ')
          ..write('detailsSyncedAt: $detailsSyncedAt')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
    id,
    code,
    name,
    family,
    criticality,
    status,
    siteId,
    siteCode,
    areaName,
    parentId,
    brand,
    model,
    serialNumber,
    qrToken,
    serverVersion,
    detailsSyncedAt,
  );
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is EquipmentItem &&
          other.id == this.id &&
          other.code == this.code &&
          other.name == this.name &&
          other.family == this.family &&
          other.criticality == this.criticality &&
          other.status == this.status &&
          other.siteId == this.siteId &&
          other.siteCode == this.siteCode &&
          other.areaName == this.areaName &&
          other.parentId == this.parentId &&
          other.brand == this.brand &&
          other.model == this.model &&
          other.serialNumber == this.serialNumber &&
          other.qrToken == this.qrToken &&
          other.serverVersion == this.serverVersion &&
          other.detailsSyncedAt == this.detailsSyncedAt);
}

class EquipmentItemsCompanion extends UpdateCompanion<EquipmentItem> {
  final Value<String> id;
  final Value<String> code;
  final Value<String> name;
  final Value<String?> family;
  final Value<String?> criticality;
  final Value<String> status;
  final Value<String?> siteId;
  final Value<String?> siteCode;
  final Value<String?> areaName;
  final Value<String?> parentId;
  final Value<String?> brand;
  final Value<String?> model;
  final Value<String?> serialNumber;
  final Value<String?> qrToken;
  final Value<int?> serverVersion;
  final Value<DateTime?> detailsSyncedAt;
  final Value<int> rowid;
  const EquipmentItemsCompanion({
    this.id = const Value.absent(),
    this.code = const Value.absent(),
    this.name = const Value.absent(),
    this.family = const Value.absent(),
    this.criticality = const Value.absent(),
    this.status = const Value.absent(),
    this.siteId = const Value.absent(),
    this.siteCode = const Value.absent(),
    this.areaName = const Value.absent(),
    this.parentId = const Value.absent(),
    this.brand = const Value.absent(),
    this.model = const Value.absent(),
    this.serialNumber = const Value.absent(),
    this.qrToken = const Value.absent(),
    this.serverVersion = const Value.absent(),
    this.detailsSyncedAt = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  EquipmentItemsCompanion.insert({
    required String id,
    required String code,
    required String name,
    this.family = const Value.absent(),
    this.criticality = const Value.absent(),
    required String status,
    this.siteId = const Value.absent(),
    this.siteCode = const Value.absent(),
    this.areaName = const Value.absent(),
    this.parentId = const Value.absent(),
    this.brand = const Value.absent(),
    this.model = const Value.absent(),
    this.serialNumber = const Value.absent(),
    this.qrToken = const Value.absent(),
    this.serverVersion = const Value.absent(),
    this.detailsSyncedAt = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       code = Value(code),
       name = Value(name),
       status = Value(status);
  static Insertable<EquipmentItem> custom({
    Expression<String>? id,
    Expression<String>? code,
    Expression<String>? name,
    Expression<String>? family,
    Expression<String>? criticality,
    Expression<String>? status,
    Expression<String>? siteId,
    Expression<String>? siteCode,
    Expression<String>? areaName,
    Expression<String>? parentId,
    Expression<String>? brand,
    Expression<String>? model,
    Expression<String>? serialNumber,
    Expression<String>? qrToken,
    Expression<int>? serverVersion,
    Expression<DateTime>? detailsSyncedAt,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (code != null) 'code': code,
      if (name != null) 'name': name,
      if (family != null) 'family': family,
      if (criticality != null) 'criticality': criticality,
      if (status != null) 'status': status,
      if (siteId != null) 'site_id': siteId,
      if (siteCode != null) 'site_code': siteCode,
      if (areaName != null) 'area_name': areaName,
      if (parentId != null) 'parent_id': parentId,
      if (brand != null) 'brand': brand,
      if (model != null) 'model': model,
      if (serialNumber != null) 'serial_number': serialNumber,
      if (qrToken != null) 'qr_token': qrToken,
      if (serverVersion != null) 'server_version': serverVersion,
      if (detailsSyncedAt != null) 'details_synced_at': detailsSyncedAt,
      if (rowid != null) 'rowid': rowid,
    });
  }

  EquipmentItemsCompanion copyWith({
    Value<String>? id,
    Value<String>? code,
    Value<String>? name,
    Value<String?>? family,
    Value<String?>? criticality,
    Value<String>? status,
    Value<String?>? siteId,
    Value<String?>? siteCode,
    Value<String?>? areaName,
    Value<String?>? parentId,
    Value<String?>? brand,
    Value<String?>? model,
    Value<String?>? serialNumber,
    Value<String?>? qrToken,
    Value<int?>? serverVersion,
    Value<DateTime?>? detailsSyncedAt,
    Value<int>? rowid,
  }) {
    return EquipmentItemsCompanion(
      id: id ?? this.id,
      code: code ?? this.code,
      name: name ?? this.name,
      family: family ?? this.family,
      criticality: criticality ?? this.criticality,
      status: status ?? this.status,
      siteId: siteId ?? this.siteId,
      siteCode: siteCode ?? this.siteCode,
      areaName: areaName ?? this.areaName,
      parentId: parentId ?? this.parentId,
      brand: brand ?? this.brand,
      model: model ?? this.model,
      serialNumber: serialNumber ?? this.serialNumber,
      qrToken: qrToken ?? this.qrToken,
      serverVersion: serverVersion ?? this.serverVersion,
      detailsSyncedAt: detailsSyncedAt ?? this.detailsSyncedAt,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (code.present) {
      map['code'] = Variable<String>(code.value);
    }
    if (name.present) {
      map['name'] = Variable<String>(name.value);
    }
    if (family.present) {
      map['family'] = Variable<String>(family.value);
    }
    if (criticality.present) {
      map['criticality'] = Variable<String>(criticality.value);
    }
    if (status.present) {
      map['status'] = Variable<String>(status.value);
    }
    if (siteId.present) {
      map['site_id'] = Variable<String>(siteId.value);
    }
    if (siteCode.present) {
      map['site_code'] = Variable<String>(siteCode.value);
    }
    if (areaName.present) {
      map['area_name'] = Variable<String>(areaName.value);
    }
    if (parentId.present) {
      map['parent_id'] = Variable<String>(parentId.value);
    }
    if (brand.present) {
      map['brand'] = Variable<String>(brand.value);
    }
    if (model.present) {
      map['model'] = Variable<String>(model.value);
    }
    if (serialNumber.present) {
      map['serial_number'] = Variable<String>(serialNumber.value);
    }
    if (qrToken.present) {
      map['qr_token'] = Variable<String>(qrToken.value);
    }
    if (serverVersion.present) {
      map['server_version'] = Variable<int>(serverVersion.value);
    }
    if (detailsSyncedAt.present) {
      map['details_synced_at'] = Variable<DateTime>(detailsSyncedAt.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('EquipmentItemsCompanion(')
          ..write('id: $id, ')
          ..write('code: $code, ')
          ..write('name: $name, ')
          ..write('family: $family, ')
          ..write('criticality: $criticality, ')
          ..write('status: $status, ')
          ..write('siteId: $siteId, ')
          ..write('siteCode: $siteCode, ')
          ..write('areaName: $areaName, ')
          ..write('parentId: $parentId, ')
          ..write('brand: $brand, ')
          ..write('model: $model, ')
          ..write('serialNumber: $serialNumber, ')
          ..write('qrToken: $qrToken, ')
          ..write('serverVersion: $serverVersion, ')
          ..write('detailsSyncedAt: $detailsSyncedAt, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $MetersTable extends Meters with TableInfo<$MetersTable, Meter> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $MetersTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _equipmentIdMeta = const VerificationMeta(
    'equipmentId',
  );
  @override
  late final GeneratedColumn<String> equipmentId = GeneratedColumn<String>(
    'equipment_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _nameMeta = const VerificationMeta('name');
  @override
  late final GeneratedColumn<String> name = GeneratedColumn<String>(
    'name',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _kindMeta = const VerificationMeta('kind');
  @override
  late final GeneratedColumn<String> kind = GeneratedColumn<String>(
    'kind',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _unitMeta = const VerificationMeta('unit');
  @override
  late final GeneratedColumn<String> unit = GeneratedColumn<String>(
    'unit',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _currentValueMeta = const VerificationMeta(
    'currentValue',
  );
  @override
  late final GeneratedColumn<double> currentValue = GeneratedColumn<double>(
    'current_value',
    aliasedName,
    true,
    type: DriftSqlType.double,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _lastReadingAtMeta = const VerificationMeta(
    'lastReadingAt',
  );
  @override
  late final GeneratedColumn<DateTime> lastReadingAt =
      GeneratedColumn<DateTime>(
        'last_reading_at',
        aliasedName,
        true,
        type: DriftSqlType.dateTime,
        requiredDuringInsert: false,
      );
  static const VerificationMeta _serverVersionMeta = const VerificationMeta(
    'serverVersion',
  );
  @override
  late final GeneratedColumn<int> serverVersion = GeneratedColumn<int>(
    'server_version',
    aliasedName,
    true,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    equipmentId,
    name,
    kind,
    unit,
    currentValue,
    lastReadingAt,
    serverVersion,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'meters';
  @override
  VerificationContext validateIntegrity(
    Insertable<Meter> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('equipment_id')) {
      context.handle(
        _equipmentIdMeta,
        equipmentId.isAcceptableOrUnknown(
          data['equipment_id']!,
          _equipmentIdMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_equipmentIdMeta);
    }
    if (data.containsKey('name')) {
      context.handle(
        _nameMeta,
        name.isAcceptableOrUnknown(data['name']!, _nameMeta),
      );
    } else if (isInserting) {
      context.missing(_nameMeta);
    }
    if (data.containsKey('kind')) {
      context.handle(
        _kindMeta,
        kind.isAcceptableOrUnknown(data['kind']!, _kindMeta),
      );
    } else if (isInserting) {
      context.missing(_kindMeta);
    }
    if (data.containsKey('unit')) {
      context.handle(
        _unitMeta,
        unit.isAcceptableOrUnknown(data['unit']!, _unitMeta),
      );
    } else if (isInserting) {
      context.missing(_unitMeta);
    }
    if (data.containsKey('current_value')) {
      context.handle(
        _currentValueMeta,
        currentValue.isAcceptableOrUnknown(
          data['current_value']!,
          _currentValueMeta,
        ),
      );
    }
    if (data.containsKey('last_reading_at')) {
      context.handle(
        _lastReadingAtMeta,
        lastReadingAt.isAcceptableOrUnknown(
          data['last_reading_at']!,
          _lastReadingAtMeta,
        ),
      );
    }
    if (data.containsKey('server_version')) {
      context.handle(
        _serverVersionMeta,
        serverVersion.isAcceptableOrUnknown(
          data['server_version']!,
          _serverVersionMeta,
        ),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  Meter map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return Meter(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      equipmentId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}equipment_id'],
      )!,
      name: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}name'],
      )!,
      kind: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}kind'],
      )!,
      unit: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}unit'],
      )!,
      currentValue: attachedDatabase.typeMapping.read(
        DriftSqlType.double,
        data['${effectivePrefix}current_value'],
      ),
      lastReadingAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}last_reading_at'],
      ),
      serverVersion: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}server_version'],
      ),
    );
  }

  @override
  $MetersTable createAlias(String alias) {
    return $MetersTable(attachedDatabase, alias);
  }
}

class Meter extends DataClass implements Insertable<Meter> {
  final String id;
  final String equipmentId;
  final String name;

  /// COUNTER (ne recule jamais) ou GAUGE.
  final String kind;
  final String unit;
  final double? currentValue;
  final DateTime? lastReadingAt;
  final int? serverVersion;
  const Meter({
    required this.id,
    required this.equipmentId,
    required this.name,
    required this.kind,
    required this.unit,
    this.currentValue,
    this.lastReadingAt,
    this.serverVersion,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['equipment_id'] = Variable<String>(equipmentId);
    map['name'] = Variable<String>(name);
    map['kind'] = Variable<String>(kind);
    map['unit'] = Variable<String>(unit);
    if (!nullToAbsent || currentValue != null) {
      map['current_value'] = Variable<double>(currentValue);
    }
    if (!nullToAbsent || lastReadingAt != null) {
      map['last_reading_at'] = Variable<DateTime>(lastReadingAt);
    }
    if (!nullToAbsent || serverVersion != null) {
      map['server_version'] = Variable<int>(serverVersion);
    }
    return map;
  }

  MetersCompanion toCompanion(bool nullToAbsent) {
    return MetersCompanion(
      id: Value(id),
      equipmentId: Value(equipmentId),
      name: Value(name),
      kind: Value(kind),
      unit: Value(unit),
      currentValue: currentValue == null && nullToAbsent
          ? const Value.absent()
          : Value(currentValue),
      lastReadingAt: lastReadingAt == null && nullToAbsent
          ? const Value.absent()
          : Value(lastReadingAt),
      serverVersion: serverVersion == null && nullToAbsent
          ? const Value.absent()
          : Value(serverVersion),
    );
  }

  factory Meter.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return Meter(
      id: serializer.fromJson<String>(json['id']),
      equipmentId: serializer.fromJson<String>(json['equipmentId']),
      name: serializer.fromJson<String>(json['name']),
      kind: serializer.fromJson<String>(json['kind']),
      unit: serializer.fromJson<String>(json['unit']),
      currentValue: serializer.fromJson<double?>(json['currentValue']),
      lastReadingAt: serializer.fromJson<DateTime?>(json['lastReadingAt']),
      serverVersion: serializer.fromJson<int?>(json['serverVersion']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'equipmentId': serializer.toJson<String>(equipmentId),
      'name': serializer.toJson<String>(name),
      'kind': serializer.toJson<String>(kind),
      'unit': serializer.toJson<String>(unit),
      'currentValue': serializer.toJson<double?>(currentValue),
      'lastReadingAt': serializer.toJson<DateTime?>(lastReadingAt),
      'serverVersion': serializer.toJson<int?>(serverVersion),
    };
  }

  Meter copyWith({
    String? id,
    String? equipmentId,
    String? name,
    String? kind,
    String? unit,
    Value<double?> currentValue = const Value.absent(),
    Value<DateTime?> lastReadingAt = const Value.absent(),
    Value<int?> serverVersion = const Value.absent(),
  }) => Meter(
    id: id ?? this.id,
    equipmentId: equipmentId ?? this.equipmentId,
    name: name ?? this.name,
    kind: kind ?? this.kind,
    unit: unit ?? this.unit,
    currentValue: currentValue.present ? currentValue.value : this.currentValue,
    lastReadingAt: lastReadingAt.present
        ? lastReadingAt.value
        : this.lastReadingAt,
    serverVersion: serverVersion.present
        ? serverVersion.value
        : this.serverVersion,
  );
  Meter copyWithCompanion(MetersCompanion data) {
    return Meter(
      id: data.id.present ? data.id.value : this.id,
      equipmentId: data.equipmentId.present
          ? data.equipmentId.value
          : this.equipmentId,
      name: data.name.present ? data.name.value : this.name,
      kind: data.kind.present ? data.kind.value : this.kind,
      unit: data.unit.present ? data.unit.value : this.unit,
      currentValue: data.currentValue.present
          ? data.currentValue.value
          : this.currentValue,
      lastReadingAt: data.lastReadingAt.present
          ? data.lastReadingAt.value
          : this.lastReadingAt,
      serverVersion: data.serverVersion.present
          ? data.serverVersion.value
          : this.serverVersion,
    );
  }

  @override
  String toString() {
    return (StringBuffer('Meter(')
          ..write('id: $id, ')
          ..write('equipmentId: $equipmentId, ')
          ..write('name: $name, ')
          ..write('kind: $kind, ')
          ..write('unit: $unit, ')
          ..write('currentValue: $currentValue, ')
          ..write('lastReadingAt: $lastReadingAt, ')
          ..write('serverVersion: $serverVersion')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
    id,
    equipmentId,
    name,
    kind,
    unit,
    currentValue,
    lastReadingAt,
    serverVersion,
  );
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is Meter &&
          other.id == this.id &&
          other.equipmentId == this.equipmentId &&
          other.name == this.name &&
          other.kind == this.kind &&
          other.unit == this.unit &&
          other.currentValue == this.currentValue &&
          other.lastReadingAt == this.lastReadingAt &&
          other.serverVersion == this.serverVersion);
}

class MetersCompanion extends UpdateCompanion<Meter> {
  final Value<String> id;
  final Value<String> equipmentId;
  final Value<String> name;
  final Value<String> kind;
  final Value<String> unit;
  final Value<double?> currentValue;
  final Value<DateTime?> lastReadingAt;
  final Value<int?> serverVersion;
  final Value<int> rowid;
  const MetersCompanion({
    this.id = const Value.absent(),
    this.equipmentId = const Value.absent(),
    this.name = const Value.absent(),
    this.kind = const Value.absent(),
    this.unit = const Value.absent(),
    this.currentValue = const Value.absent(),
    this.lastReadingAt = const Value.absent(),
    this.serverVersion = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  MetersCompanion.insert({
    required String id,
    required String equipmentId,
    required String name,
    required String kind,
    required String unit,
    this.currentValue = const Value.absent(),
    this.lastReadingAt = const Value.absent(),
    this.serverVersion = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       equipmentId = Value(equipmentId),
       name = Value(name),
       kind = Value(kind),
       unit = Value(unit);
  static Insertable<Meter> custom({
    Expression<String>? id,
    Expression<String>? equipmentId,
    Expression<String>? name,
    Expression<String>? kind,
    Expression<String>? unit,
    Expression<double>? currentValue,
    Expression<DateTime>? lastReadingAt,
    Expression<int>? serverVersion,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (equipmentId != null) 'equipment_id': equipmentId,
      if (name != null) 'name': name,
      if (kind != null) 'kind': kind,
      if (unit != null) 'unit': unit,
      if (currentValue != null) 'current_value': currentValue,
      if (lastReadingAt != null) 'last_reading_at': lastReadingAt,
      if (serverVersion != null) 'server_version': serverVersion,
      if (rowid != null) 'rowid': rowid,
    });
  }

  MetersCompanion copyWith({
    Value<String>? id,
    Value<String>? equipmentId,
    Value<String>? name,
    Value<String>? kind,
    Value<String>? unit,
    Value<double?>? currentValue,
    Value<DateTime?>? lastReadingAt,
    Value<int?>? serverVersion,
    Value<int>? rowid,
  }) {
    return MetersCompanion(
      id: id ?? this.id,
      equipmentId: equipmentId ?? this.equipmentId,
      name: name ?? this.name,
      kind: kind ?? this.kind,
      unit: unit ?? this.unit,
      currentValue: currentValue ?? this.currentValue,
      lastReadingAt: lastReadingAt ?? this.lastReadingAt,
      serverVersion: serverVersion ?? this.serverVersion,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (equipmentId.present) {
      map['equipment_id'] = Variable<String>(equipmentId.value);
    }
    if (name.present) {
      map['name'] = Variable<String>(name.value);
    }
    if (kind.present) {
      map['kind'] = Variable<String>(kind.value);
    }
    if (unit.present) {
      map['unit'] = Variable<String>(unit.value);
    }
    if (currentValue.present) {
      map['current_value'] = Variable<double>(currentValue.value);
    }
    if (lastReadingAt.present) {
      map['last_reading_at'] = Variable<DateTime>(lastReadingAt.value);
    }
    if (serverVersion.present) {
      map['server_version'] = Variable<int>(serverVersion.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('MetersCompanion(')
          ..write('id: $id, ')
          ..write('equipmentId: $equipmentId, ')
          ..write('name: $name, ')
          ..write('kind: $kind, ')
          ..write('unit: $unit, ')
          ..write('currentValue: $currentValue, ')
          ..write('lastReadingAt: $lastReadingAt, ')
          ..write('serverVersion: $serverVersion, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $MeterReadingsTable extends MeterReadings
    with TableInfo<$MeterReadingsTable, MeterReading> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $MeterReadingsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _meterIdMeta = const VerificationMeta(
    'meterId',
  );
  @override
  late final GeneratedColumn<String> meterId = GeneratedColumn<String>(
    'meter_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _valueMeta = const VerificationMeta('value');
  @override
  late final GeneratedColumn<double> value = GeneratedColumn<double>(
    'value',
    aliasedName,
    false,
    type: DriftSqlType.double,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _readAtMeta = const VerificationMeta('readAt');
  @override
  late final GeneratedColumn<DateTime> readAt = GeneratedColumn<DateTime>(
    'read_at',
    aliasedName,
    false,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _pendingMeta = const VerificationMeta(
    'pending',
  );
  @override
  late final GeneratedColumn<bool> pending = GeneratedColumn<bool>(
    'pending',
    aliasedName,
    false,
    type: DriftSqlType.bool,
    requiredDuringInsert: false,
    defaultConstraints: GeneratedColumn.constraintIsAlways(
      'CHECK ("pending" IN (0, 1))',
    ),
    defaultValue: const Constant(true),
  );
  @override
  List<GeneratedColumn> get $columns => [id, meterId, value, readAt, pending];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'meter_readings';
  @override
  VerificationContext validateIntegrity(
    Insertable<MeterReading> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('meter_id')) {
      context.handle(
        _meterIdMeta,
        meterId.isAcceptableOrUnknown(data['meter_id']!, _meterIdMeta),
      );
    } else if (isInserting) {
      context.missing(_meterIdMeta);
    }
    if (data.containsKey('value')) {
      context.handle(
        _valueMeta,
        value.isAcceptableOrUnknown(data['value']!, _valueMeta),
      );
    } else if (isInserting) {
      context.missing(_valueMeta);
    }
    if (data.containsKey('read_at')) {
      context.handle(
        _readAtMeta,
        readAt.isAcceptableOrUnknown(data['read_at']!, _readAtMeta),
      );
    } else if (isInserting) {
      context.missing(_readAtMeta);
    }
    if (data.containsKey('pending')) {
      context.handle(
        _pendingMeta,
        pending.isAcceptableOrUnknown(data['pending']!, _pendingMeta),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  MeterReading map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return MeterReading(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      meterId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}meter_id'],
      )!,
      value: attachedDatabase.typeMapping.read(
        DriftSqlType.double,
        data['${effectivePrefix}value'],
      )!,
      readAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}read_at'],
      )!,
      pending: attachedDatabase.typeMapping.read(
        DriftSqlType.bool,
        data['${effectivePrefix}pending'],
      )!,
    );
  }

  @override
  $MeterReadingsTable createAlias(String alias) {
    return $MeterReadingsTable(attachedDatabase, alias);
  }
}

class MeterReading extends DataClass implements Insertable<MeterReading> {
  final String id;
  final String meterId;
  final double value;

  /// Heure du téléphone ; corrigée de l'écart d'horloge à l'envoi.
  final DateTime readAt;
  final bool pending;
  const MeterReading({
    required this.id,
    required this.meterId,
    required this.value,
    required this.readAt,
    required this.pending,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['meter_id'] = Variable<String>(meterId);
    map['value'] = Variable<double>(value);
    map['read_at'] = Variable<DateTime>(readAt);
    map['pending'] = Variable<bool>(pending);
    return map;
  }

  MeterReadingsCompanion toCompanion(bool nullToAbsent) {
    return MeterReadingsCompanion(
      id: Value(id),
      meterId: Value(meterId),
      value: Value(value),
      readAt: Value(readAt),
      pending: Value(pending),
    );
  }

  factory MeterReading.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return MeterReading(
      id: serializer.fromJson<String>(json['id']),
      meterId: serializer.fromJson<String>(json['meterId']),
      value: serializer.fromJson<double>(json['value']),
      readAt: serializer.fromJson<DateTime>(json['readAt']),
      pending: serializer.fromJson<bool>(json['pending']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'meterId': serializer.toJson<String>(meterId),
      'value': serializer.toJson<double>(value),
      'readAt': serializer.toJson<DateTime>(readAt),
      'pending': serializer.toJson<bool>(pending),
    };
  }

  MeterReading copyWith({
    String? id,
    String? meterId,
    double? value,
    DateTime? readAt,
    bool? pending,
  }) => MeterReading(
    id: id ?? this.id,
    meterId: meterId ?? this.meterId,
    value: value ?? this.value,
    readAt: readAt ?? this.readAt,
    pending: pending ?? this.pending,
  );
  MeterReading copyWithCompanion(MeterReadingsCompanion data) {
    return MeterReading(
      id: data.id.present ? data.id.value : this.id,
      meterId: data.meterId.present ? data.meterId.value : this.meterId,
      value: data.value.present ? data.value.value : this.value,
      readAt: data.readAt.present ? data.readAt.value : this.readAt,
      pending: data.pending.present ? data.pending.value : this.pending,
    );
  }

  @override
  String toString() {
    return (StringBuffer('MeterReading(')
          ..write('id: $id, ')
          ..write('meterId: $meterId, ')
          ..write('value: $value, ')
          ..write('readAt: $readAt, ')
          ..write('pending: $pending')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(id, meterId, value, readAt, pending);
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is MeterReading &&
          other.id == this.id &&
          other.meterId == this.meterId &&
          other.value == this.value &&
          other.readAt == this.readAt &&
          other.pending == this.pending);
}

class MeterReadingsCompanion extends UpdateCompanion<MeterReading> {
  final Value<String> id;
  final Value<String> meterId;
  final Value<double> value;
  final Value<DateTime> readAt;
  final Value<bool> pending;
  final Value<int> rowid;
  const MeterReadingsCompanion({
    this.id = const Value.absent(),
    this.meterId = const Value.absent(),
    this.value = const Value.absent(),
    this.readAt = const Value.absent(),
    this.pending = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  MeterReadingsCompanion.insert({
    required String id,
    required String meterId,
    required double value,
    required DateTime readAt,
    this.pending = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       meterId = Value(meterId),
       value = Value(value),
       readAt = Value(readAt);
  static Insertable<MeterReading> custom({
    Expression<String>? id,
    Expression<String>? meterId,
    Expression<double>? value,
    Expression<DateTime>? readAt,
    Expression<bool>? pending,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (meterId != null) 'meter_id': meterId,
      if (value != null) 'value': value,
      if (readAt != null) 'read_at': readAt,
      if (pending != null) 'pending': pending,
      if (rowid != null) 'rowid': rowid,
    });
  }

  MeterReadingsCompanion copyWith({
    Value<String>? id,
    Value<String>? meterId,
    Value<double>? value,
    Value<DateTime>? readAt,
    Value<bool>? pending,
    Value<int>? rowid,
  }) {
    return MeterReadingsCompanion(
      id: id ?? this.id,
      meterId: meterId ?? this.meterId,
      value: value ?? this.value,
      readAt: readAt ?? this.readAt,
      pending: pending ?? this.pending,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (meterId.present) {
      map['meter_id'] = Variable<String>(meterId.value);
    }
    if (value.present) {
      map['value'] = Variable<double>(value.value);
    }
    if (readAt.present) {
      map['read_at'] = Variable<DateTime>(readAt.value);
    }
    if (pending.present) {
      map['pending'] = Variable<bool>(pending.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('MeterReadingsCompanion(')
          ..write('id: $id, ')
          ..write('meterId: $meterId, ')
          ..write('value: $value, ')
          ..write('readAt: $readAt, ')
          ..write('pending: $pending, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $EquipmentDocumentsTable extends EquipmentDocuments
    with TableInfo<$EquipmentDocumentsTable, EquipmentDocument> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $EquipmentDocumentsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _equipmentIdMeta = const VerificationMeta(
    'equipmentId',
  );
  @override
  late final GeneratedColumn<String> equipmentId = GeneratedColumn<String>(
    'equipment_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _docTypeMeta = const VerificationMeta(
    'docType',
  );
  @override
  late final GeneratedColumn<String> docType = GeneratedColumn<String>(
    'doc_type',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _titleMeta = const VerificationMeta('title');
  @override
  late final GeneratedColumn<String> title = GeneratedColumn<String>(
    'title',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _fileNameMeta = const VerificationMeta(
    'fileName',
  );
  @override
  late final GeneratedColumn<String> fileName = GeneratedColumn<String>(
    'file_name',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _contentTypeMeta = const VerificationMeta(
    'contentType',
  );
  @override
  late final GeneratedColumn<String> contentType = GeneratedColumn<String>(
    'content_type',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _sizeBytesMeta = const VerificationMeta(
    'sizeBytes',
  );
  @override
  late final GeneratedColumn<int> sizeBytes = GeneratedColumn<int>(
    'size_bytes',
    aliasedName,
    false,
    type: DriftSqlType.int,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _localPathMeta = const VerificationMeta(
    'localPath',
  );
  @override
  late final GeneratedColumn<String> localPath = GeneratedColumn<String>(
    'local_path',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _lastOpenedAtMeta = const VerificationMeta(
    'lastOpenedAt',
  );
  @override
  late final GeneratedColumn<DateTime> lastOpenedAt = GeneratedColumn<DateTime>(
    'last_opened_at',
    aliasedName,
    true,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: false,
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    equipmentId,
    docType,
    title,
    fileName,
    contentType,
    sizeBytes,
    localPath,
    lastOpenedAt,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'equipment_documents';
  @override
  VerificationContext validateIntegrity(
    Insertable<EquipmentDocument> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('equipment_id')) {
      context.handle(
        _equipmentIdMeta,
        equipmentId.isAcceptableOrUnknown(
          data['equipment_id']!,
          _equipmentIdMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_equipmentIdMeta);
    }
    if (data.containsKey('doc_type')) {
      context.handle(
        _docTypeMeta,
        docType.isAcceptableOrUnknown(data['doc_type']!, _docTypeMeta),
      );
    }
    if (data.containsKey('title')) {
      context.handle(
        _titleMeta,
        title.isAcceptableOrUnknown(data['title']!, _titleMeta),
      );
    } else if (isInserting) {
      context.missing(_titleMeta);
    }
    if (data.containsKey('file_name')) {
      context.handle(
        _fileNameMeta,
        fileName.isAcceptableOrUnknown(data['file_name']!, _fileNameMeta),
      );
    } else if (isInserting) {
      context.missing(_fileNameMeta);
    }
    if (data.containsKey('content_type')) {
      context.handle(
        _contentTypeMeta,
        contentType.isAcceptableOrUnknown(
          data['content_type']!,
          _contentTypeMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_contentTypeMeta);
    }
    if (data.containsKey('size_bytes')) {
      context.handle(
        _sizeBytesMeta,
        sizeBytes.isAcceptableOrUnknown(data['size_bytes']!, _sizeBytesMeta),
      );
    } else if (isInserting) {
      context.missing(_sizeBytesMeta);
    }
    if (data.containsKey('local_path')) {
      context.handle(
        _localPathMeta,
        localPath.isAcceptableOrUnknown(data['local_path']!, _localPathMeta),
      );
    }
    if (data.containsKey('last_opened_at')) {
      context.handle(
        _lastOpenedAtMeta,
        lastOpenedAt.isAcceptableOrUnknown(
          data['last_opened_at']!,
          _lastOpenedAtMeta,
        ),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  EquipmentDocument map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return EquipmentDocument(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      equipmentId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}equipment_id'],
      )!,
      docType: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}doc_type'],
      ),
      title: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}title'],
      )!,
      fileName: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}file_name'],
      )!,
      contentType: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}content_type'],
      )!,
      sizeBytes: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}size_bytes'],
      )!,
      localPath: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}local_path'],
      ),
      lastOpenedAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}last_opened_at'],
      ),
    );
  }

  @override
  $EquipmentDocumentsTable createAlias(String alias) {
    return $EquipmentDocumentsTable(attachedDatabase, alias);
  }
}

class EquipmentDocument extends DataClass
    implements Insertable<EquipmentDocument> {
  final String id;
  final String equipmentId;
  final String? docType;
  final String title;
  final String fileName;
  final String contentType;
  final int sizeBytes;

  /// Fichier en cache (null tant que le document n'a pas été ouvert) ; éviction LRU sur [lastOpenedAt].
  final String? localPath;
  final DateTime? lastOpenedAt;
  const EquipmentDocument({
    required this.id,
    required this.equipmentId,
    this.docType,
    required this.title,
    required this.fileName,
    required this.contentType,
    required this.sizeBytes,
    this.localPath,
    this.lastOpenedAt,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['equipment_id'] = Variable<String>(equipmentId);
    if (!nullToAbsent || docType != null) {
      map['doc_type'] = Variable<String>(docType);
    }
    map['title'] = Variable<String>(title);
    map['file_name'] = Variable<String>(fileName);
    map['content_type'] = Variable<String>(contentType);
    map['size_bytes'] = Variable<int>(sizeBytes);
    if (!nullToAbsent || localPath != null) {
      map['local_path'] = Variable<String>(localPath);
    }
    if (!nullToAbsent || lastOpenedAt != null) {
      map['last_opened_at'] = Variable<DateTime>(lastOpenedAt);
    }
    return map;
  }

  EquipmentDocumentsCompanion toCompanion(bool nullToAbsent) {
    return EquipmentDocumentsCompanion(
      id: Value(id),
      equipmentId: Value(equipmentId),
      docType: docType == null && nullToAbsent
          ? const Value.absent()
          : Value(docType),
      title: Value(title),
      fileName: Value(fileName),
      contentType: Value(contentType),
      sizeBytes: Value(sizeBytes),
      localPath: localPath == null && nullToAbsent
          ? const Value.absent()
          : Value(localPath),
      lastOpenedAt: lastOpenedAt == null && nullToAbsent
          ? const Value.absent()
          : Value(lastOpenedAt),
    );
  }

  factory EquipmentDocument.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return EquipmentDocument(
      id: serializer.fromJson<String>(json['id']),
      equipmentId: serializer.fromJson<String>(json['equipmentId']),
      docType: serializer.fromJson<String?>(json['docType']),
      title: serializer.fromJson<String>(json['title']),
      fileName: serializer.fromJson<String>(json['fileName']),
      contentType: serializer.fromJson<String>(json['contentType']),
      sizeBytes: serializer.fromJson<int>(json['sizeBytes']),
      localPath: serializer.fromJson<String?>(json['localPath']),
      lastOpenedAt: serializer.fromJson<DateTime?>(json['lastOpenedAt']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'equipmentId': serializer.toJson<String>(equipmentId),
      'docType': serializer.toJson<String?>(docType),
      'title': serializer.toJson<String>(title),
      'fileName': serializer.toJson<String>(fileName),
      'contentType': serializer.toJson<String>(contentType),
      'sizeBytes': serializer.toJson<int>(sizeBytes),
      'localPath': serializer.toJson<String?>(localPath),
      'lastOpenedAt': serializer.toJson<DateTime?>(lastOpenedAt),
    };
  }

  EquipmentDocument copyWith({
    String? id,
    String? equipmentId,
    Value<String?> docType = const Value.absent(),
    String? title,
    String? fileName,
    String? contentType,
    int? sizeBytes,
    Value<String?> localPath = const Value.absent(),
    Value<DateTime?> lastOpenedAt = const Value.absent(),
  }) => EquipmentDocument(
    id: id ?? this.id,
    equipmentId: equipmentId ?? this.equipmentId,
    docType: docType.present ? docType.value : this.docType,
    title: title ?? this.title,
    fileName: fileName ?? this.fileName,
    contentType: contentType ?? this.contentType,
    sizeBytes: sizeBytes ?? this.sizeBytes,
    localPath: localPath.present ? localPath.value : this.localPath,
    lastOpenedAt: lastOpenedAt.present ? lastOpenedAt.value : this.lastOpenedAt,
  );
  EquipmentDocument copyWithCompanion(EquipmentDocumentsCompanion data) {
    return EquipmentDocument(
      id: data.id.present ? data.id.value : this.id,
      equipmentId: data.equipmentId.present
          ? data.equipmentId.value
          : this.equipmentId,
      docType: data.docType.present ? data.docType.value : this.docType,
      title: data.title.present ? data.title.value : this.title,
      fileName: data.fileName.present ? data.fileName.value : this.fileName,
      contentType: data.contentType.present
          ? data.contentType.value
          : this.contentType,
      sizeBytes: data.sizeBytes.present ? data.sizeBytes.value : this.sizeBytes,
      localPath: data.localPath.present ? data.localPath.value : this.localPath,
      lastOpenedAt: data.lastOpenedAt.present
          ? data.lastOpenedAt.value
          : this.lastOpenedAt,
    );
  }

  @override
  String toString() {
    return (StringBuffer('EquipmentDocument(')
          ..write('id: $id, ')
          ..write('equipmentId: $equipmentId, ')
          ..write('docType: $docType, ')
          ..write('title: $title, ')
          ..write('fileName: $fileName, ')
          ..write('contentType: $contentType, ')
          ..write('sizeBytes: $sizeBytes, ')
          ..write('localPath: $localPath, ')
          ..write('lastOpenedAt: $lastOpenedAt')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
    id,
    equipmentId,
    docType,
    title,
    fileName,
    contentType,
    sizeBytes,
    localPath,
    lastOpenedAt,
  );
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is EquipmentDocument &&
          other.id == this.id &&
          other.equipmentId == this.equipmentId &&
          other.docType == this.docType &&
          other.title == this.title &&
          other.fileName == this.fileName &&
          other.contentType == this.contentType &&
          other.sizeBytes == this.sizeBytes &&
          other.localPath == this.localPath &&
          other.lastOpenedAt == this.lastOpenedAt);
}

class EquipmentDocumentsCompanion extends UpdateCompanion<EquipmentDocument> {
  final Value<String> id;
  final Value<String> equipmentId;
  final Value<String?> docType;
  final Value<String> title;
  final Value<String> fileName;
  final Value<String> contentType;
  final Value<int> sizeBytes;
  final Value<String?> localPath;
  final Value<DateTime?> lastOpenedAt;
  final Value<int> rowid;
  const EquipmentDocumentsCompanion({
    this.id = const Value.absent(),
    this.equipmentId = const Value.absent(),
    this.docType = const Value.absent(),
    this.title = const Value.absent(),
    this.fileName = const Value.absent(),
    this.contentType = const Value.absent(),
    this.sizeBytes = const Value.absent(),
    this.localPath = const Value.absent(),
    this.lastOpenedAt = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  EquipmentDocumentsCompanion.insert({
    required String id,
    required String equipmentId,
    this.docType = const Value.absent(),
    required String title,
    required String fileName,
    required String contentType,
    required int sizeBytes,
    this.localPath = const Value.absent(),
    this.lastOpenedAt = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       equipmentId = Value(equipmentId),
       title = Value(title),
       fileName = Value(fileName),
       contentType = Value(contentType),
       sizeBytes = Value(sizeBytes);
  static Insertable<EquipmentDocument> custom({
    Expression<String>? id,
    Expression<String>? equipmentId,
    Expression<String>? docType,
    Expression<String>? title,
    Expression<String>? fileName,
    Expression<String>? contentType,
    Expression<int>? sizeBytes,
    Expression<String>? localPath,
    Expression<DateTime>? lastOpenedAt,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (equipmentId != null) 'equipment_id': equipmentId,
      if (docType != null) 'doc_type': docType,
      if (title != null) 'title': title,
      if (fileName != null) 'file_name': fileName,
      if (contentType != null) 'content_type': contentType,
      if (sizeBytes != null) 'size_bytes': sizeBytes,
      if (localPath != null) 'local_path': localPath,
      if (lastOpenedAt != null) 'last_opened_at': lastOpenedAt,
      if (rowid != null) 'rowid': rowid,
    });
  }

  EquipmentDocumentsCompanion copyWith({
    Value<String>? id,
    Value<String>? equipmentId,
    Value<String?>? docType,
    Value<String>? title,
    Value<String>? fileName,
    Value<String>? contentType,
    Value<int>? sizeBytes,
    Value<String?>? localPath,
    Value<DateTime?>? lastOpenedAt,
    Value<int>? rowid,
  }) {
    return EquipmentDocumentsCompanion(
      id: id ?? this.id,
      equipmentId: equipmentId ?? this.equipmentId,
      docType: docType ?? this.docType,
      title: title ?? this.title,
      fileName: fileName ?? this.fileName,
      contentType: contentType ?? this.contentType,
      sizeBytes: sizeBytes ?? this.sizeBytes,
      localPath: localPath ?? this.localPath,
      lastOpenedAt: lastOpenedAt ?? this.lastOpenedAt,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (equipmentId.present) {
      map['equipment_id'] = Variable<String>(equipmentId.value);
    }
    if (docType.present) {
      map['doc_type'] = Variable<String>(docType.value);
    }
    if (title.present) {
      map['title'] = Variable<String>(title.value);
    }
    if (fileName.present) {
      map['file_name'] = Variable<String>(fileName.value);
    }
    if (contentType.present) {
      map['content_type'] = Variable<String>(contentType.value);
    }
    if (sizeBytes.present) {
      map['size_bytes'] = Variable<int>(sizeBytes.value);
    }
    if (localPath.present) {
      map['local_path'] = Variable<String>(localPath.value);
    }
    if (lastOpenedAt.present) {
      map['last_opened_at'] = Variable<DateTime>(lastOpenedAt.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('EquipmentDocumentsCompanion(')
          ..write('id: $id, ')
          ..write('equipmentId: $equipmentId, ')
          ..write('docType: $docType, ')
          ..write('title: $title, ')
          ..write('fileName: $fileName, ')
          ..write('contentType: $contentType, ')
          ..write('sizeBytes: $sizeBytes, ')
          ..write('localPath: $localPath, ')
          ..write('lastOpenedAt: $lastOpenedAt, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $EquipmentHistoryEntriesTable extends EquipmentHistoryEntries
    with TableInfo<$EquipmentHistoryEntriesTable, EquipmentHistoryEntry> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $EquipmentHistoryEntriesTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _equipmentIdMeta = const VerificationMeta(
    'equipmentId',
  );
  @override
  late final GeneratedColumn<String> equipmentId = GeneratedColumn<String>(
    'equipment_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _kindMeta = const VerificationMeta('kind');
  @override
  late final GeneratedColumn<String> kind = GeneratedColumn<String>(
    'kind',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _occurredAtMeta = const VerificationMeta(
    'occurredAt',
  );
  @override
  late final GeneratedColumn<DateTime> occurredAt = GeneratedColumn<DateTime>(
    'occurred_at',
    aliasedName,
    false,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _referenceMeta = const VerificationMeta(
    'reference',
  );
  @override
  late final GeneratedColumn<String> reference = GeneratedColumn<String>(
    'reference',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _titleMeta = const VerificationMeta('title');
  @override
  late final GeneratedColumn<String> title = GeneratedColumn<String>(
    'title',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _statusMeta = const VerificationMeta('status');
  @override
  late final GeneratedColumn<String> status = GeneratedColumn<String>(
    'status',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _quantityMeta = const VerificationMeta(
    'quantity',
  );
  @override
  late final GeneratedColumn<double> quantity = GeneratedColumn<double>(
    'quantity',
    aliasedName,
    true,
    type: DriftSqlType.double,
    requiredDuringInsert: false,
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    equipmentId,
    kind,
    occurredAt,
    reference,
    title,
    status,
    quantity,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'equipment_history_entries';
  @override
  VerificationContext validateIntegrity(
    Insertable<EquipmentHistoryEntry> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('equipment_id')) {
      context.handle(
        _equipmentIdMeta,
        equipmentId.isAcceptableOrUnknown(
          data['equipment_id']!,
          _equipmentIdMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_equipmentIdMeta);
    }
    if (data.containsKey('kind')) {
      context.handle(
        _kindMeta,
        kind.isAcceptableOrUnknown(data['kind']!, _kindMeta),
      );
    } else if (isInserting) {
      context.missing(_kindMeta);
    }
    if (data.containsKey('occurred_at')) {
      context.handle(
        _occurredAtMeta,
        occurredAt.isAcceptableOrUnknown(data['occurred_at']!, _occurredAtMeta),
      );
    } else if (isInserting) {
      context.missing(_occurredAtMeta);
    }
    if (data.containsKey('reference')) {
      context.handle(
        _referenceMeta,
        reference.isAcceptableOrUnknown(data['reference']!, _referenceMeta),
      );
    }
    if (data.containsKey('title')) {
      context.handle(
        _titleMeta,
        title.isAcceptableOrUnknown(data['title']!, _titleMeta),
      );
    }
    if (data.containsKey('status')) {
      context.handle(
        _statusMeta,
        status.isAcceptableOrUnknown(data['status']!, _statusMeta),
      );
    }
    if (data.containsKey('quantity')) {
      context.handle(
        _quantityMeta,
        quantity.isAcceptableOrUnknown(data['quantity']!, _quantityMeta),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id, equipmentId};
  @override
  EquipmentHistoryEntry map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return EquipmentHistoryEntry(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      equipmentId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}equipment_id'],
      )!,
      kind: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}kind'],
      )!,
      occurredAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}occurred_at'],
      )!,
      reference: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}reference'],
      ),
      title: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}title'],
      ),
      status: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}status'],
      ),
      quantity: attachedDatabase.typeMapping.read(
        DriftSqlType.double,
        data['${effectivePrefix}quantity'],
      ),
    );
  }

  @override
  $EquipmentHistoryEntriesTable createAlias(String alias) {
    return $EquipmentHistoryEntriesTable(attachedDatabase, alias);
  }
}

class EquipmentHistoryEntry extends DataClass
    implements Insertable<EquipmentHistoryEntry> {
  final String id;
  final String equipmentId;

  /// WORK_REQUEST, WORK_ORDER ou PART_CONSUMPTION.
  final String kind;
  final DateTime occurredAt;
  final String? reference;
  final String? title;
  final String? status;
  final double? quantity;
  const EquipmentHistoryEntry({
    required this.id,
    required this.equipmentId,
    required this.kind,
    required this.occurredAt,
    this.reference,
    this.title,
    this.status,
    this.quantity,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['equipment_id'] = Variable<String>(equipmentId);
    map['kind'] = Variable<String>(kind);
    map['occurred_at'] = Variable<DateTime>(occurredAt);
    if (!nullToAbsent || reference != null) {
      map['reference'] = Variable<String>(reference);
    }
    if (!nullToAbsent || title != null) {
      map['title'] = Variable<String>(title);
    }
    if (!nullToAbsent || status != null) {
      map['status'] = Variable<String>(status);
    }
    if (!nullToAbsent || quantity != null) {
      map['quantity'] = Variable<double>(quantity);
    }
    return map;
  }

  EquipmentHistoryEntriesCompanion toCompanion(bool nullToAbsent) {
    return EquipmentHistoryEntriesCompanion(
      id: Value(id),
      equipmentId: Value(equipmentId),
      kind: Value(kind),
      occurredAt: Value(occurredAt),
      reference: reference == null && nullToAbsent
          ? const Value.absent()
          : Value(reference),
      title: title == null && nullToAbsent
          ? const Value.absent()
          : Value(title),
      status: status == null && nullToAbsent
          ? const Value.absent()
          : Value(status),
      quantity: quantity == null && nullToAbsent
          ? const Value.absent()
          : Value(quantity),
    );
  }

  factory EquipmentHistoryEntry.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return EquipmentHistoryEntry(
      id: serializer.fromJson<String>(json['id']),
      equipmentId: serializer.fromJson<String>(json['equipmentId']),
      kind: serializer.fromJson<String>(json['kind']),
      occurredAt: serializer.fromJson<DateTime>(json['occurredAt']),
      reference: serializer.fromJson<String?>(json['reference']),
      title: serializer.fromJson<String?>(json['title']),
      status: serializer.fromJson<String?>(json['status']),
      quantity: serializer.fromJson<double?>(json['quantity']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'equipmentId': serializer.toJson<String>(equipmentId),
      'kind': serializer.toJson<String>(kind),
      'occurredAt': serializer.toJson<DateTime>(occurredAt),
      'reference': serializer.toJson<String?>(reference),
      'title': serializer.toJson<String?>(title),
      'status': serializer.toJson<String?>(status),
      'quantity': serializer.toJson<double?>(quantity),
    };
  }

  EquipmentHistoryEntry copyWith({
    String? id,
    String? equipmentId,
    String? kind,
    DateTime? occurredAt,
    Value<String?> reference = const Value.absent(),
    Value<String?> title = const Value.absent(),
    Value<String?> status = const Value.absent(),
    Value<double?> quantity = const Value.absent(),
  }) => EquipmentHistoryEntry(
    id: id ?? this.id,
    equipmentId: equipmentId ?? this.equipmentId,
    kind: kind ?? this.kind,
    occurredAt: occurredAt ?? this.occurredAt,
    reference: reference.present ? reference.value : this.reference,
    title: title.present ? title.value : this.title,
    status: status.present ? status.value : this.status,
    quantity: quantity.present ? quantity.value : this.quantity,
  );
  EquipmentHistoryEntry copyWithCompanion(
    EquipmentHistoryEntriesCompanion data,
  ) {
    return EquipmentHistoryEntry(
      id: data.id.present ? data.id.value : this.id,
      equipmentId: data.equipmentId.present
          ? data.equipmentId.value
          : this.equipmentId,
      kind: data.kind.present ? data.kind.value : this.kind,
      occurredAt: data.occurredAt.present
          ? data.occurredAt.value
          : this.occurredAt,
      reference: data.reference.present ? data.reference.value : this.reference,
      title: data.title.present ? data.title.value : this.title,
      status: data.status.present ? data.status.value : this.status,
      quantity: data.quantity.present ? data.quantity.value : this.quantity,
    );
  }

  @override
  String toString() {
    return (StringBuffer('EquipmentHistoryEntry(')
          ..write('id: $id, ')
          ..write('equipmentId: $equipmentId, ')
          ..write('kind: $kind, ')
          ..write('occurredAt: $occurredAt, ')
          ..write('reference: $reference, ')
          ..write('title: $title, ')
          ..write('status: $status, ')
          ..write('quantity: $quantity')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
    id,
    equipmentId,
    kind,
    occurredAt,
    reference,
    title,
    status,
    quantity,
  );
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is EquipmentHistoryEntry &&
          other.id == this.id &&
          other.equipmentId == this.equipmentId &&
          other.kind == this.kind &&
          other.occurredAt == this.occurredAt &&
          other.reference == this.reference &&
          other.title == this.title &&
          other.status == this.status &&
          other.quantity == this.quantity);
}

class EquipmentHistoryEntriesCompanion
    extends UpdateCompanion<EquipmentHistoryEntry> {
  final Value<String> id;
  final Value<String> equipmentId;
  final Value<String> kind;
  final Value<DateTime> occurredAt;
  final Value<String?> reference;
  final Value<String?> title;
  final Value<String?> status;
  final Value<double?> quantity;
  final Value<int> rowid;
  const EquipmentHistoryEntriesCompanion({
    this.id = const Value.absent(),
    this.equipmentId = const Value.absent(),
    this.kind = const Value.absent(),
    this.occurredAt = const Value.absent(),
    this.reference = const Value.absent(),
    this.title = const Value.absent(),
    this.status = const Value.absent(),
    this.quantity = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  EquipmentHistoryEntriesCompanion.insert({
    required String id,
    required String equipmentId,
    required String kind,
    required DateTime occurredAt,
    this.reference = const Value.absent(),
    this.title = const Value.absent(),
    this.status = const Value.absent(),
    this.quantity = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       equipmentId = Value(equipmentId),
       kind = Value(kind),
       occurredAt = Value(occurredAt);
  static Insertable<EquipmentHistoryEntry> custom({
    Expression<String>? id,
    Expression<String>? equipmentId,
    Expression<String>? kind,
    Expression<DateTime>? occurredAt,
    Expression<String>? reference,
    Expression<String>? title,
    Expression<String>? status,
    Expression<double>? quantity,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (equipmentId != null) 'equipment_id': equipmentId,
      if (kind != null) 'kind': kind,
      if (occurredAt != null) 'occurred_at': occurredAt,
      if (reference != null) 'reference': reference,
      if (title != null) 'title': title,
      if (status != null) 'status': status,
      if (quantity != null) 'quantity': quantity,
      if (rowid != null) 'rowid': rowid,
    });
  }

  EquipmentHistoryEntriesCompanion copyWith({
    Value<String>? id,
    Value<String>? equipmentId,
    Value<String>? kind,
    Value<DateTime>? occurredAt,
    Value<String?>? reference,
    Value<String?>? title,
    Value<String?>? status,
    Value<double?>? quantity,
    Value<int>? rowid,
  }) {
    return EquipmentHistoryEntriesCompanion(
      id: id ?? this.id,
      equipmentId: equipmentId ?? this.equipmentId,
      kind: kind ?? this.kind,
      occurredAt: occurredAt ?? this.occurredAt,
      reference: reference ?? this.reference,
      title: title ?? this.title,
      status: status ?? this.status,
      quantity: quantity ?? this.quantity,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (equipmentId.present) {
      map['equipment_id'] = Variable<String>(equipmentId.value);
    }
    if (kind.present) {
      map['kind'] = Variable<String>(kind.value);
    }
    if (occurredAt.present) {
      map['occurred_at'] = Variable<DateTime>(occurredAt.value);
    }
    if (reference.present) {
      map['reference'] = Variable<String>(reference.value);
    }
    if (title.present) {
      map['title'] = Variable<String>(title.value);
    }
    if (status.present) {
      map['status'] = Variable<String>(status.value);
    }
    if (quantity.present) {
      map['quantity'] = Variable<double>(quantity.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('EquipmentHistoryEntriesCompanion(')
          ..write('id: $id, ')
          ..write('equipmentId: $equipmentId, ')
          ..write('kind: $kind, ')
          ..write('occurredAt: $occurredAt, ')
          ..write('reference: $reference, ')
          ..write('title: $title, ')
          ..write('status: $status, ')
          ..write('quantity: $quantity, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $WorkOrdersTable extends WorkOrders
    with TableInfo<$WorkOrdersTable, WorkOrder> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $WorkOrdersTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _numberMeta = const VerificationMeta('number');
  @override
  late final GeneratedColumn<String> number = GeneratedColumn<String>(
    'number',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _titleMeta = const VerificationMeta('title');
  @override
  late final GeneratedColumn<String> title = GeneratedColumn<String>(
    'title',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _typeMeta = const VerificationMeta('type');
  @override
  late final GeneratedColumn<String> type = GeneratedColumn<String>(
    'type',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _priorityMeta = const VerificationMeta(
    'priority',
  );
  @override
  late final GeneratedColumn<String> priority = GeneratedColumn<String>(
    'priority',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _statusMeta = const VerificationMeta('status');
  @override
  late final GeneratedColumn<String> status = GeneratedColumn<String>(
    'status',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _equipmentIdMeta = const VerificationMeta(
    'equipmentId',
  );
  @override
  late final GeneratedColumn<String> equipmentId = GeneratedColumn<String>(
    'equipment_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _equipmentCodeMeta = const VerificationMeta(
    'equipmentCode',
  );
  @override
  late final GeneratedColumn<String> equipmentCode = GeneratedColumn<String>(
    'equipment_code',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _equipmentNameMeta = const VerificationMeta(
    'equipmentName',
  );
  @override
  late final GeneratedColumn<String> equipmentName = GeneratedColumn<String>(
    'equipment_name',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _equipmentCriticalityMeta =
      const VerificationMeta('equipmentCriticality');
  @override
  late final GeneratedColumn<String> equipmentCriticality =
      GeneratedColumn<String>(
        'equipment_criticality',
        aliasedName,
        true,
        type: DriftSqlType.string,
        requiredDuringInsert: false,
      );
  static const VerificationMeta _areaNameMeta = const VerificationMeta(
    'areaName',
  );
  @override
  late final GeneratedColumn<String> areaName = GeneratedColumn<String>(
    'area_name',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _plannedStartMeta = const VerificationMeta(
    'plannedStart',
  );
  @override
  late final GeneratedColumn<DateTime> plannedStart = GeneratedColumn<DateTime>(
    'planned_start',
    aliasedName,
    true,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _dueAtMeta = const VerificationMeta('dueAt');
  @override
  late final GeneratedColumn<DateTime> dueAt = GeneratedColumn<DateTime>(
    'due_at',
    aliasedName,
    true,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _estimatedMinutesMeta = const VerificationMeta(
    'estimatedMinutes',
  );
  @override
  late final GeneratedColumn<int> estimatedMinutes = GeneratedColumn<int>(
    'estimated_minutes',
    aliasedName,
    true,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _assigneesJsonMeta = const VerificationMeta(
    'assigneesJson',
  );
  @override
  late final GeneratedColumn<String> assigneesJson = GeneratedColumn<String>(
    'assignees_json',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
    defaultValue: const Constant('[]'),
  );
  static const VerificationMeta _lotoRequiredMeta = const VerificationMeta(
    'lotoRequired',
  );
  @override
  late final GeneratedColumn<bool> lotoRequired = GeneratedColumn<bool>(
    'loto_required',
    aliasedName,
    false,
    type: DriftSqlType.bool,
    requiredDuringInsert: false,
    defaultConstraints: GeneratedColumn.constraintIsAlways(
      'CHECK ("loto_required" IN (0, 1))',
    ),
    defaultValue: const Constant(false),
  );
  static const VerificationMeta _lotoCompletedMeta = const VerificationMeta(
    'lotoCompleted',
  );
  @override
  late final GeneratedColumn<bool> lotoCompleted = GeneratedColumn<bool>(
    'loto_completed',
    aliasedName,
    false,
    type: DriftSqlType.bool,
    requiredDuringInsert: false,
    defaultConstraints: GeneratedColumn.constraintIsAlways(
      'CHECK ("loto_completed" IN (0, 1))',
    ),
    defaultValue: const Constant(false),
  );
  static const VerificationMeta _downtimeStartMeta = const VerificationMeta(
    'downtimeStart',
  );
  @override
  late final GeneratedColumn<DateTime> downtimeStart =
      GeneratedColumn<DateTime>(
        'downtime_start',
        aliasedName,
        true,
        type: DriftSqlType.dateTime,
        requiredDuringInsert: false,
      );
  static const VerificationMeta _downtimeEndMeta = const VerificationMeta(
    'downtimeEnd',
  );
  @override
  late final GeneratedColumn<DateTime> downtimeEnd = GeneratedColumn<DateTime>(
    'downtime_end',
    aliasedName,
    true,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _descriptionMeta = const VerificationMeta(
    'description',
  );
  @override
  late final GeneratedColumn<String> description = GeneratedColumn<String>(
    'description',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _symptomCodeIdMeta = const VerificationMeta(
    'symptomCodeId',
  );
  @override
  late final GeneratedColumn<String> symptomCodeId = GeneratedColumn<String>(
    'symptom_code_id',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _causeCodeIdMeta = const VerificationMeta(
    'causeCodeId',
  );
  @override
  late final GeneratedColumn<String> causeCodeId = GeneratedColumn<String>(
    'cause_code_id',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _remedyCodeIdMeta = const VerificationMeta(
    'remedyCodeId',
  );
  @override
  late final GeneratedColumn<String> remedyCodeId = GeneratedColumn<String>(
    'remedy_code_id',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _actionReportMeta = const VerificationMeta(
    'actionReport',
  );
  @override
  late final GeneratedColumn<String> actionReport = GeneratedColumn<String>(
    'action_report',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _machineRestartedAtMeta =
      const VerificationMeta('machineRestartedAt');
  @override
  late final GeneratedColumn<DateTime> machineRestartedAt =
      GeneratedColumn<DateTime>(
        'machine_restarted_at',
        aliasedName,
        true,
        type: DriftSqlType.dateTime,
        requiredDuringInsert: false,
      );
  static const VerificationMeta _allowedTransitionsJsonMeta =
      const VerificationMeta('allowedTransitionsJson');
  @override
  late final GeneratedColumn<String> allowedTransitionsJson =
      GeneratedColumn<String>(
        'allowed_transitions_json',
        aliasedName,
        false,
        type: DriftSqlType.string,
        requiredDuringInsert: false,
        defaultValue: const Constant('[]'),
      );
  static const VerificationMeta _preventivePlanNameMeta =
      const VerificationMeta('preventivePlanName');
  @override
  late final GeneratedColumn<String> preventivePlanName =
      GeneratedColumn<String>(
        'preventive_plan_name',
        aliasedName,
        true,
        type: DriftSqlType.string,
        requiredDuringInsert: false,
      );
  static const VerificationMeta _workRequestNumberMeta = const VerificationMeta(
    'workRequestNumber',
  );
  @override
  late final GeneratedColumn<String> workRequestNumber =
      GeneratedColumn<String>(
        'work_request_number',
        aliasedName,
        true,
        type: DriftSqlType.string,
        requiredDuringInsert: false,
      );
  static const VerificationMeta _tasksTotalMeta = const VerificationMeta(
    'tasksTotal',
  );
  @override
  late final GeneratedColumn<int> tasksTotal = GeneratedColumn<int>(
    'tasks_total',
    aliasedName,
    false,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
    defaultValue: const Constant(0),
  );
  static const VerificationMeta _tasksDoneMeta = const VerificationMeta(
    'tasksDone',
  );
  @override
  late final GeneratedColumn<int> tasksDone = GeneratedColumn<int>(
    'tasks_done',
    aliasedName,
    false,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
    defaultValue: const Constant(0),
  );
  static const VerificationMeta _serverVersionMeta = const VerificationMeta(
    'serverVersion',
  );
  @override
  late final GeneratedColumn<int> serverVersion = GeneratedColumn<int>(
    'server_version',
    aliasedName,
    true,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _serverUpdatedAtMeta = const VerificationMeta(
    'serverUpdatedAt',
  );
  @override
  late final GeneratedColumn<DateTime> serverUpdatedAt =
      GeneratedColumn<DateTime>(
        'server_updated_at',
        aliasedName,
        true,
        type: DriftSqlType.dateTime,
        requiredDuringInsert: false,
      );
  static const VerificationMeta _removedAtMeta = const VerificationMeta(
    'removedAt',
  );
  @override
  late final GeneratedColumn<DateTime> removedAt = GeneratedColumn<DateTime>(
    'removed_at',
    aliasedName,
    true,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: false,
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    number,
    title,
    type,
    priority,
    status,
    equipmentId,
    equipmentCode,
    equipmentName,
    equipmentCriticality,
    areaName,
    plannedStart,
    dueAt,
    estimatedMinutes,
    assigneesJson,
    lotoRequired,
    lotoCompleted,
    downtimeStart,
    downtimeEnd,
    description,
    symptomCodeId,
    causeCodeId,
    remedyCodeId,
    actionReport,
    machineRestartedAt,
    allowedTransitionsJson,
    preventivePlanName,
    workRequestNumber,
    tasksTotal,
    tasksDone,
    serverVersion,
    serverUpdatedAt,
    removedAt,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'work_orders';
  @override
  VerificationContext validateIntegrity(
    Insertable<WorkOrder> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('number')) {
      context.handle(
        _numberMeta,
        number.isAcceptableOrUnknown(data['number']!, _numberMeta),
      );
    } else if (isInserting) {
      context.missing(_numberMeta);
    }
    if (data.containsKey('title')) {
      context.handle(
        _titleMeta,
        title.isAcceptableOrUnknown(data['title']!, _titleMeta),
      );
    } else if (isInserting) {
      context.missing(_titleMeta);
    }
    if (data.containsKey('type')) {
      context.handle(
        _typeMeta,
        type.isAcceptableOrUnknown(data['type']!, _typeMeta),
      );
    } else if (isInserting) {
      context.missing(_typeMeta);
    }
    if (data.containsKey('priority')) {
      context.handle(
        _priorityMeta,
        priority.isAcceptableOrUnknown(data['priority']!, _priorityMeta),
      );
    } else if (isInserting) {
      context.missing(_priorityMeta);
    }
    if (data.containsKey('status')) {
      context.handle(
        _statusMeta,
        status.isAcceptableOrUnknown(data['status']!, _statusMeta),
      );
    } else if (isInserting) {
      context.missing(_statusMeta);
    }
    if (data.containsKey('equipment_id')) {
      context.handle(
        _equipmentIdMeta,
        equipmentId.isAcceptableOrUnknown(
          data['equipment_id']!,
          _equipmentIdMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_equipmentIdMeta);
    }
    if (data.containsKey('equipment_code')) {
      context.handle(
        _equipmentCodeMeta,
        equipmentCode.isAcceptableOrUnknown(
          data['equipment_code']!,
          _equipmentCodeMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_equipmentCodeMeta);
    }
    if (data.containsKey('equipment_name')) {
      context.handle(
        _equipmentNameMeta,
        equipmentName.isAcceptableOrUnknown(
          data['equipment_name']!,
          _equipmentNameMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_equipmentNameMeta);
    }
    if (data.containsKey('equipment_criticality')) {
      context.handle(
        _equipmentCriticalityMeta,
        equipmentCriticality.isAcceptableOrUnknown(
          data['equipment_criticality']!,
          _equipmentCriticalityMeta,
        ),
      );
    }
    if (data.containsKey('area_name')) {
      context.handle(
        _areaNameMeta,
        areaName.isAcceptableOrUnknown(data['area_name']!, _areaNameMeta),
      );
    }
    if (data.containsKey('planned_start')) {
      context.handle(
        _plannedStartMeta,
        plannedStart.isAcceptableOrUnknown(
          data['planned_start']!,
          _plannedStartMeta,
        ),
      );
    }
    if (data.containsKey('due_at')) {
      context.handle(
        _dueAtMeta,
        dueAt.isAcceptableOrUnknown(data['due_at']!, _dueAtMeta),
      );
    }
    if (data.containsKey('estimated_minutes')) {
      context.handle(
        _estimatedMinutesMeta,
        estimatedMinutes.isAcceptableOrUnknown(
          data['estimated_minutes']!,
          _estimatedMinutesMeta,
        ),
      );
    }
    if (data.containsKey('assignees_json')) {
      context.handle(
        _assigneesJsonMeta,
        assigneesJson.isAcceptableOrUnknown(
          data['assignees_json']!,
          _assigneesJsonMeta,
        ),
      );
    }
    if (data.containsKey('loto_required')) {
      context.handle(
        _lotoRequiredMeta,
        lotoRequired.isAcceptableOrUnknown(
          data['loto_required']!,
          _lotoRequiredMeta,
        ),
      );
    }
    if (data.containsKey('loto_completed')) {
      context.handle(
        _lotoCompletedMeta,
        lotoCompleted.isAcceptableOrUnknown(
          data['loto_completed']!,
          _lotoCompletedMeta,
        ),
      );
    }
    if (data.containsKey('downtime_start')) {
      context.handle(
        _downtimeStartMeta,
        downtimeStart.isAcceptableOrUnknown(
          data['downtime_start']!,
          _downtimeStartMeta,
        ),
      );
    }
    if (data.containsKey('downtime_end')) {
      context.handle(
        _downtimeEndMeta,
        downtimeEnd.isAcceptableOrUnknown(
          data['downtime_end']!,
          _downtimeEndMeta,
        ),
      );
    }
    if (data.containsKey('description')) {
      context.handle(
        _descriptionMeta,
        description.isAcceptableOrUnknown(
          data['description']!,
          _descriptionMeta,
        ),
      );
    }
    if (data.containsKey('symptom_code_id')) {
      context.handle(
        _symptomCodeIdMeta,
        symptomCodeId.isAcceptableOrUnknown(
          data['symptom_code_id']!,
          _symptomCodeIdMeta,
        ),
      );
    }
    if (data.containsKey('cause_code_id')) {
      context.handle(
        _causeCodeIdMeta,
        causeCodeId.isAcceptableOrUnknown(
          data['cause_code_id']!,
          _causeCodeIdMeta,
        ),
      );
    }
    if (data.containsKey('remedy_code_id')) {
      context.handle(
        _remedyCodeIdMeta,
        remedyCodeId.isAcceptableOrUnknown(
          data['remedy_code_id']!,
          _remedyCodeIdMeta,
        ),
      );
    }
    if (data.containsKey('action_report')) {
      context.handle(
        _actionReportMeta,
        actionReport.isAcceptableOrUnknown(
          data['action_report']!,
          _actionReportMeta,
        ),
      );
    }
    if (data.containsKey('machine_restarted_at')) {
      context.handle(
        _machineRestartedAtMeta,
        machineRestartedAt.isAcceptableOrUnknown(
          data['machine_restarted_at']!,
          _machineRestartedAtMeta,
        ),
      );
    }
    if (data.containsKey('allowed_transitions_json')) {
      context.handle(
        _allowedTransitionsJsonMeta,
        allowedTransitionsJson.isAcceptableOrUnknown(
          data['allowed_transitions_json']!,
          _allowedTransitionsJsonMeta,
        ),
      );
    }
    if (data.containsKey('preventive_plan_name')) {
      context.handle(
        _preventivePlanNameMeta,
        preventivePlanName.isAcceptableOrUnknown(
          data['preventive_plan_name']!,
          _preventivePlanNameMeta,
        ),
      );
    }
    if (data.containsKey('work_request_number')) {
      context.handle(
        _workRequestNumberMeta,
        workRequestNumber.isAcceptableOrUnknown(
          data['work_request_number']!,
          _workRequestNumberMeta,
        ),
      );
    }
    if (data.containsKey('tasks_total')) {
      context.handle(
        _tasksTotalMeta,
        tasksTotal.isAcceptableOrUnknown(data['tasks_total']!, _tasksTotalMeta),
      );
    }
    if (data.containsKey('tasks_done')) {
      context.handle(
        _tasksDoneMeta,
        tasksDone.isAcceptableOrUnknown(data['tasks_done']!, _tasksDoneMeta),
      );
    }
    if (data.containsKey('server_version')) {
      context.handle(
        _serverVersionMeta,
        serverVersion.isAcceptableOrUnknown(
          data['server_version']!,
          _serverVersionMeta,
        ),
      );
    }
    if (data.containsKey('server_updated_at')) {
      context.handle(
        _serverUpdatedAtMeta,
        serverUpdatedAt.isAcceptableOrUnknown(
          data['server_updated_at']!,
          _serverUpdatedAtMeta,
        ),
      );
    }
    if (data.containsKey('removed_at')) {
      context.handle(
        _removedAtMeta,
        removedAt.isAcceptableOrUnknown(data['removed_at']!, _removedAtMeta),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  WorkOrder map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return WorkOrder(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      number: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}number'],
      )!,
      title: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}title'],
      )!,
      type: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}type'],
      )!,
      priority: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}priority'],
      )!,
      status: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}status'],
      )!,
      equipmentId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}equipment_id'],
      )!,
      equipmentCode: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}equipment_code'],
      )!,
      equipmentName: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}equipment_name'],
      )!,
      equipmentCriticality: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}equipment_criticality'],
      ),
      areaName: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}area_name'],
      ),
      plannedStart: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}planned_start'],
      ),
      dueAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}due_at'],
      ),
      estimatedMinutes: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}estimated_minutes'],
      ),
      assigneesJson: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}assignees_json'],
      )!,
      lotoRequired: attachedDatabase.typeMapping.read(
        DriftSqlType.bool,
        data['${effectivePrefix}loto_required'],
      )!,
      lotoCompleted: attachedDatabase.typeMapping.read(
        DriftSqlType.bool,
        data['${effectivePrefix}loto_completed'],
      )!,
      downtimeStart: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}downtime_start'],
      ),
      downtimeEnd: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}downtime_end'],
      ),
      description: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}description'],
      ),
      symptomCodeId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}symptom_code_id'],
      ),
      causeCodeId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}cause_code_id'],
      ),
      remedyCodeId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}remedy_code_id'],
      ),
      actionReport: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}action_report'],
      ),
      machineRestartedAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}machine_restarted_at'],
      ),
      allowedTransitionsJson: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}allowed_transitions_json'],
      )!,
      preventivePlanName: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}preventive_plan_name'],
      ),
      workRequestNumber: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}work_request_number'],
      ),
      tasksTotal: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}tasks_total'],
      )!,
      tasksDone: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}tasks_done'],
      )!,
      serverVersion: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}server_version'],
      ),
      serverUpdatedAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}server_updated_at'],
      ),
      removedAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}removed_at'],
      ),
    );
  }

  @override
  $WorkOrdersTable createAlias(String alias) {
    return $WorkOrdersTable(attachedDatabase, alias);
  }
}

class WorkOrder extends DataClass implements Insertable<WorkOrder> {
  final String id;
  final String number;
  final String title;

  /// CORRECTIVE, PREVENTIVE…
  final String type;

  /// LOW, MEDIUM, HIGH, CRITICAL.
  final String priority;
  final String status;
  final String equipmentId;
  final String equipmentCode;
  final String equipmentName;
  final String? equipmentCriticality;
  final String? areaName;
  final DateTime? plannedStart;
  final DateTime? dueAt;
  final int? estimatedMinutes;
  final String assigneesJson;
  final bool lotoRequired;
  final bool lotoCompleted;
  final DateTime? downtimeStart;
  final DateTime? downtimeEnd;
  final String? description;
  final String? symptomCodeId;
  final String? causeCodeId;
  final String? remedyCodeId;
  final String? actionReport;

  /// Heure de remise en marche saisie sur le téléphone (envoyée avec le passage à DONE).
  final DateTime? machineRestartedAt;
  final String allowedTransitionsJson;
  final String? preventivePlanName;
  final String? workRequestNumber;
  final int tasksTotal;
  final int tasksDone;
  final int? serverVersion;
  final DateTime? serverUpdatedAt;

  /// Technicien retiré de l'OT (flux de synchro) alors que des saisies restent à envoyer : l'OT est gardé,
  /// avec le bandeau « retiré de cet OT », jusqu'à ce que la file soit vide pour lui.
  final DateTime? removedAt;
  const WorkOrder({
    required this.id,
    required this.number,
    required this.title,
    required this.type,
    required this.priority,
    required this.status,
    required this.equipmentId,
    required this.equipmentCode,
    required this.equipmentName,
    this.equipmentCriticality,
    this.areaName,
    this.plannedStart,
    this.dueAt,
    this.estimatedMinutes,
    required this.assigneesJson,
    required this.lotoRequired,
    required this.lotoCompleted,
    this.downtimeStart,
    this.downtimeEnd,
    this.description,
    this.symptomCodeId,
    this.causeCodeId,
    this.remedyCodeId,
    this.actionReport,
    this.machineRestartedAt,
    required this.allowedTransitionsJson,
    this.preventivePlanName,
    this.workRequestNumber,
    required this.tasksTotal,
    required this.tasksDone,
    this.serverVersion,
    this.serverUpdatedAt,
    this.removedAt,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['number'] = Variable<String>(number);
    map['title'] = Variable<String>(title);
    map['type'] = Variable<String>(type);
    map['priority'] = Variable<String>(priority);
    map['status'] = Variable<String>(status);
    map['equipment_id'] = Variable<String>(equipmentId);
    map['equipment_code'] = Variable<String>(equipmentCode);
    map['equipment_name'] = Variable<String>(equipmentName);
    if (!nullToAbsent || equipmentCriticality != null) {
      map['equipment_criticality'] = Variable<String>(equipmentCriticality);
    }
    if (!nullToAbsent || areaName != null) {
      map['area_name'] = Variable<String>(areaName);
    }
    if (!nullToAbsent || plannedStart != null) {
      map['planned_start'] = Variable<DateTime>(plannedStart);
    }
    if (!nullToAbsent || dueAt != null) {
      map['due_at'] = Variable<DateTime>(dueAt);
    }
    if (!nullToAbsent || estimatedMinutes != null) {
      map['estimated_minutes'] = Variable<int>(estimatedMinutes);
    }
    map['assignees_json'] = Variable<String>(assigneesJson);
    map['loto_required'] = Variable<bool>(lotoRequired);
    map['loto_completed'] = Variable<bool>(lotoCompleted);
    if (!nullToAbsent || downtimeStart != null) {
      map['downtime_start'] = Variable<DateTime>(downtimeStart);
    }
    if (!nullToAbsent || downtimeEnd != null) {
      map['downtime_end'] = Variable<DateTime>(downtimeEnd);
    }
    if (!nullToAbsent || description != null) {
      map['description'] = Variable<String>(description);
    }
    if (!nullToAbsent || symptomCodeId != null) {
      map['symptom_code_id'] = Variable<String>(symptomCodeId);
    }
    if (!nullToAbsent || causeCodeId != null) {
      map['cause_code_id'] = Variable<String>(causeCodeId);
    }
    if (!nullToAbsent || remedyCodeId != null) {
      map['remedy_code_id'] = Variable<String>(remedyCodeId);
    }
    if (!nullToAbsent || actionReport != null) {
      map['action_report'] = Variable<String>(actionReport);
    }
    if (!nullToAbsent || machineRestartedAt != null) {
      map['machine_restarted_at'] = Variable<DateTime>(machineRestartedAt);
    }
    map['allowed_transitions_json'] = Variable<String>(allowedTransitionsJson);
    if (!nullToAbsent || preventivePlanName != null) {
      map['preventive_plan_name'] = Variable<String>(preventivePlanName);
    }
    if (!nullToAbsent || workRequestNumber != null) {
      map['work_request_number'] = Variable<String>(workRequestNumber);
    }
    map['tasks_total'] = Variable<int>(tasksTotal);
    map['tasks_done'] = Variable<int>(tasksDone);
    if (!nullToAbsent || serverVersion != null) {
      map['server_version'] = Variable<int>(serverVersion);
    }
    if (!nullToAbsent || serverUpdatedAt != null) {
      map['server_updated_at'] = Variable<DateTime>(serverUpdatedAt);
    }
    if (!nullToAbsent || removedAt != null) {
      map['removed_at'] = Variable<DateTime>(removedAt);
    }
    return map;
  }

  WorkOrdersCompanion toCompanion(bool nullToAbsent) {
    return WorkOrdersCompanion(
      id: Value(id),
      number: Value(number),
      title: Value(title),
      type: Value(type),
      priority: Value(priority),
      status: Value(status),
      equipmentId: Value(equipmentId),
      equipmentCode: Value(equipmentCode),
      equipmentName: Value(equipmentName),
      equipmentCriticality: equipmentCriticality == null && nullToAbsent
          ? const Value.absent()
          : Value(equipmentCriticality),
      areaName: areaName == null && nullToAbsent
          ? const Value.absent()
          : Value(areaName),
      plannedStart: plannedStart == null && nullToAbsent
          ? const Value.absent()
          : Value(plannedStart),
      dueAt: dueAt == null && nullToAbsent
          ? const Value.absent()
          : Value(dueAt),
      estimatedMinutes: estimatedMinutes == null && nullToAbsent
          ? const Value.absent()
          : Value(estimatedMinutes),
      assigneesJson: Value(assigneesJson),
      lotoRequired: Value(lotoRequired),
      lotoCompleted: Value(lotoCompleted),
      downtimeStart: downtimeStart == null && nullToAbsent
          ? const Value.absent()
          : Value(downtimeStart),
      downtimeEnd: downtimeEnd == null && nullToAbsent
          ? const Value.absent()
          : Value(downtimeEnd),
      description: description == null && nullToAbsent
          ? const Value.absent()
          : Value(description),
      symptomCodeId: symptomCodeId == null && nullToAbsent
          ? const Value.absent()
          : Value(symptomCodeId),
      causeCodeId: causeCodeId == null && nullToAbsent
          ? const Value.absent()
          : Value(causeCodeId),
      remedyCodeId: remedyCodeId == null && nullToAbsent
          ? const Value.absent()
          : Value(remedyCodeId),
      actionReport: actionReport == null && nullToAbsent
          ? const Value.absent()
          : Value(actionReport),
      machineRestartedAt: machineRestartedAt == null && nullToAbsent
          ? const Value.absent()
          : Value(machineRestartedAt),
      allowedTransitionsJson: Value(allowedTransitionsJson),
      preventivePlanName: preventivePlanName == null && nullToAbsent
          ? const Value.absent()
          : Value(preventivePlanName),
      workRequestNumber: workRequestNumber == null && nullToAbsent
          ? const Value.absent()
          : Value(workRequestNumber),
      tasksTotal: Value(tasksTotal),
      tasksDone: Value(tasksDone),
      serverVersion: serverVersion == null && nullToAbsent
          ? const Value.absent()
          : Value(serverVersion),
      serverUpdatedAt: serverUpdatedAt == null && nullToAbsent
          ? const Value.absent()
          : Value(serverUpdatedAt),
      removedAt: removedAt == null && nullToAbsent
          ? const Value.absent()
          : Value(removedAt),
    );
  }

  factory WorkOrder.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return WorkOrder(
      id: serializer.fromJson<String>(json['id']),
      number: serializer.fromJson<String>(json['number']),
      title: serializer.fromJson<String>(json['title']),
      type: serializer.fromJson<String>(json['type']),
      priority: serializer.fromJson<String>(json['priority']),
      status: serializer.fromJson<String>(json['status']),
      equipmentId: serializer.fromJson<String>(json['equipmentId']),
      equipmentCode: serializer.fromJson<String>(json['equipmentCode']),
      equipmentName: serializer.fromJson<String>(json['equipmentName']),
      equipmentCriticality: serializer.fromJson<String?>(
        json['equipmentCriticality'],
      ),
      areaName: serializer.fromJson<String?>(json['areaName']),
      plannedStart: serializer.fromJson<DateTime?>(json['plannedStart']),
      dueAt: serializer.fromJson<DateTime?>(json['dueAt']),
      estimatedMinutes: serializer.fromJson<int?>(json['estimatedMinutes']),
      assigneesJson: serializer.fromJson<String>(json['assigneesJson']),
      lotoRequired: serializer.fromJson<bool>(json['lotoRequired']),
      lotoCompleted: serializer.fromJson<bool>(json['lotoCompleted']),
      downtimeStart: serializer.fromJson<DateTime?>(json['downtimeStart']),
      downtimeEnd: serializer.fromJson<DateTime?>(json['downtimeEnd']),
      description: serializer.fromJson<String?>(json['description']),
      symptomCodeId: serializer.fromJson<String?>(json['symptomCodeId']),
      causeCodeId: serializer.fromJson<String?>(json['causeCodeId']),
      remedyCodeId: serializer.fromJson<String?>(json['remedyCodeId']),
      actionReport: serializer.fromJson<String?>(json['actionReport']),
      machineRestartedAt: serializer.fromJson<DateTime?>(
        json['machineRestartedAt'],
      ),
      allowedTransitionsJson: serializer.fromJson<String>(
        json['allowedTransitionsJson'],
      ),
      preventivePlanName: serializer.fromJson<String?>(
        json['preventivePlanName'],
      ),
      workRequestNumber: serializer.fromJson<String?>(
        json['workRequestNumber'],
      ),
      tasksTotal: serializer.fromJson<int>(json['tasksTotal']),
      tasksDone: serializer.fromJson<int>(json['tasksDone']),
      serverVersion: serializer.fromJson<int?>(json['serverVersion']),
      serverUpdatedAt: serializer.fromJson<DateTime?>(json['serverUpdatedAt']),
      removedAt: serializer.fromJson<DateTime?>(json['removedAt']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'number': serializer.toJson<String>(number),
      'title': serializer.toJson<String>(title),
      'type': serializer.toJson<String>(type),
      'priority': serializer.toJson<String>(priority),
      'status': serializer.toJson<String>(status),
      'equipmentId': serializer.toJson<String>(equipmentId),
      'equipmentCode': serializer.toJson<String>(equipmentCode),
      'equipmentName': serializer.toJson<String>(equipmentName),
      'equipmentCriticality': serializer.toJson<String?>(equipmentCriticality),
      'areaName': serializer.toJson<String?>(areaName),
      'plannedStart': serializer.toJson<DateTime?>(plannedStart),
      'dueAt': serializer.toJson<DateTime?>(dueAt),
      'estimatedMinutes': serializer.toJson<int?>(estimatedMinutes),
      'assigneesJson': serializer.toJson<String>(assigneesJson),
      'lotoRequired': serializer.toJson<bool>(lotoRequired),
      'lotoCompleted': serializer.toJson<bool>(lotoCompleted),
      'downtimeStart': serializer.toJson<DateTime?>(downtimeStart),
      'downtimeEnd': serializer.toJson<DateTime?>(downtimeEnd),
      'description': serializer.toJson<String?>(description),
      'symptomCodeId': serializer.toJson<String?>(symptomCodeId),
      'causeCodeId': serializer.toJson<String?>(causeCodeId),
      'remedyCodeId': serializer.toJson<String?>(remedyCodeId),
      'actionReport': serializer.toJson<String?>(actionReport),
      'machineRestartedAt': serializer.toJson<DateTime?>(machineRestartedAt),
      'allowedTransitionsJson': serializer.toJson<String>(
        allowedTransitionsJson,
      ),
      'preventivePlanName': serializer.toJson<String?>(preventivePlanName),
      'workRequestNumber': serializer.toJson<String?>(workRequestNumber),
      'tasksTotal': serializer.toJson<int>(tasksTotal),
      'tasksDone': serializer.toJson<int>(tasksDone),
      'serverVersion': serializer.toJson<int?>(serverVersion),
      'serverUpdatedAt': serializer.toJson<DateTime?>(serverUpdatedAt),
      'removedAt': serializer.toJson<DateTime?>(removedAt),
    };
  }

  WorkOrder copyWith({
    String? id,
    String? number,
    String? title,
    String? type,
    String? priority,
    String? status,
    String? equipmentId,
    String? equipmentCode,
    String? equipmentName,
    Value<String?> equipmentCriticality = const Value.absent(),
    Value<String?> areaName = const Value.absent(),
    Value<DateTime?> plannedStart = const Value.absent(),
    Value<DateTime?> dueAt = const Value.absent(),
    Value<int?> estimatedMinutes = const Value.absent(),
    String? assigneesJson,
    bool? lotoRequired,
    bool? lotoCompleted,
    Value<DateTime?> downtimeStart = const Value.absent(),
    Value<DateTime?> downtimeEnd = const Value.absent(),
    Value<String?> description = const Value.absent(),
    Value<String?> symptomCodeId = const Value.absent(),
    Value<String?> causeCodeId = const Value.absent(),
    Value<String?> remedyCodeId = const Value.absent(),
    Value<String?> actionReport = const Value.absent(),
    Value<DateTime?> machineRestartedAt = const Value.absent(),
    String? allowedTransitionsJson,
    Value<String?> preventivePlanName = const Value.absent(),
    Value<String?> workRequestNumber = const Value.absent(),
    int? tasksTotal,
    int? tasksDone,
    Value<int?> serverVersion = const Value.absent(),
    Value<DateTime?> serverUpdatedAt = const Value.absent(),
    Value<DateTime?> removedAt = const Value.absent(),
  }) => WorkOrder(
    id: id ?? this.id,
    number: number ?? this.number,
    title: title ?? this.title,
    type: type ?? this.type,
    priority: priority ?? this.priority,
    status: status ?? this.status,
    equipmentId: equipmentId ?? this.equipmentId,
    equipmentCode: equipmentCode ?? this.equipmentCode,
    equipmentName: equipmentName ?? this.equipmentName,
    equipmentCriticality: equipmentCriticality.present
        ? equipmentCriticality.value
        : this.equipmentCriticality,
    areaName: areaName.present ? areaName.value : this.areaName,
    plannedStart: plannedStart.present ? plannedStart.value : this.plannedStart,
    dueAt: dueAt.present ? dueAt.value : this.dueAt,
    estimatedMinutes: estimatedMinutes.present
        ? estimatedMinutes.value
        : this.estimatedMinutes,
    assigneesJson: assigneesJson ?? this.assigneesJson,
    lotoRequired: lotoRequired ?? this.lotoRequired,
    lotoCompleted: lotoCompleted ?? this.lotoCompleted,
    downtimeStart: downtimeStart.present
        ? downtimeStart.value
        : this.downtimeStart,
    downtimeEnd: downtimeEnd.present ? downtimeEnd.value : this.downtimeEnd,
    description: description.present ? description.value : this.description,
    symptomCodeId: symptomCodeId.present
        ? symptomCodeId.value
        : this.symptomCodeId,
    causeCodeId: causeCodeId.present ? causeCodeId.value : this.causeCodeId,
    remedyCodeId: remedyCodeId.present ? remedyCodeId.value : this.remedyCodeId,
    actionReport: actionReport.present ? actionReport.value : this.actionReport,
    machineRestartedAt: machineRestartedAt.present
        ? machineRestartedAt.value
        : this.machineRestartedAt,
    allowedTransitionsJson:
        allowedTransitionsJson ?? this.allowedTransitionsJson,
    preventivePlanName: preventivePlanName.present
        ? preventivePlanName.value
        : this.preventivePlanName,
    workRequestNumber: workRequestNumber.present
        ? workRequestNumber.value
        : this.workRequestNumber,
    tasksTotal: tasksTotal ?? this.tasksTotal,
    tasksDone: tasksDone ?? this.tasksDone,
    serverVersion: serverVersion.present
        ? serverVersion.value
        : this.serverVersion,
    serverUpdatedAt: serverUpdatedAt.present
        ? serverUpdatedAt.value
        : this.serverUpdatedAt,
    removedAt: removedAt.present ? removedAt.value : this.removedAt,
  );
  WorkOrder copyWithCompanion(WorkOrdersCompanion data) {
    return WorkOrder(
      id: data.id.present ? data.id.value : this.id,
      number: data.number.present ? data.number.value : this.number,
      title: data.title.present ? data.title.value : this.title,
      type: data.type.present ? data.type.value : this.type,
      priority: data.priority.present ? data.priority.value : this.priority,
      status: data.status.present ? data.status.value : this.status,
      equipmentId: data.equipmentId.present
          ? data.equipmentId.value
          : this.equipmentId,
      equipmentCode: data.equipmentCode.present
          ? data.equipmentCode.value
          : this.equipmentCode,
      equipmentName: data.equipmentName.present
          ? data.equipmentName.value
          : this.equipmentName,
      equipmentCriticality: data.equipmentCriticality.present
          ? data.equipmentCriticality.value
          : this.equipmentCriticality,
      areaName: data.areaName.present ? data.areaName.value : this.areaName,
      plannedStart: data.plannedStart.present
          ? data.plannedStart.value
          : this.plannedStart,
      dueAt: data.dueAt.present ? data.dueAt.value : this.dueAt,
      estimatedMinutes: data.estimatedMinutes.present
          ? data.estimatedMinutes.value
          : this.estimatedMinutes,
      assigneesJson: data.assigneesJson.present
          ? data.assigneesJson.value
          : this.assigneesJson,
      lotoRequired: data.lotoRequired.present
          ? data.lotoRequired.value
          : this.lotoRequired,
      lotoCompleted: data.lotoCompleted.present
          ? data.lotoCompleted.value
          : this.lotoCompleted,
      downtimeStart: data.downtimeStart.present
          ? data.downtimeStart.value
          : this.downtimeStart,
      downtimeEnd: data.downtimeEnd.present
          ? data.downtimeEnd.value
          : this.downtimeEnd,
      description: data.description.present
          ? data.description.value
          : this.description,
      symptomCodeId: data.symptomCodeId.present
          ? data.symptomCodeId.value
          : this.symptomCodeId,
      causeCodeId: data.causeCodeId.present
          ? data.causeCodeId.value
          : this.causeCodeId,
      remedyCodeId: data.remedyCodeId.present
          ? data.remedyCodeId.value
          : this.remedyCodeId,
      actionReport: data.actionReport.present
          ? data.actionReport.value
          : this.actionReport,
      machineRestartedAt: data.machineRestartedAt.present
          ? data.machineRestartedAt.value
          : this.machineRestartedAt,
      allowedTransitionsJson: data.allowedTransitionsJson.present
          ? data.allowedTransitionsJson.value
          : this.allowedTransitionsJson,
      preventivePlanName: data.preventivePlanName.present
          ? data.preventivePlanName.value
          : this.preventivePlanName,
      workRequestNumber: data.workRequestNumber.present
          ? data.workRequestNumber.value
          : this.workRequestNumber,
      tasksTotal: data.tasksTotal.present
          ? data.tasksTotal.value
          : this.tasksTotal,
      tasksDone: data.tasksDone.present ? data.tasksDone.value : this.tasksDone,
      serverVersion: data.serverVersion.present
          ? data.serverVersion.value
          : this.serverVersion,
      serverUpdatedAt: data.serverUpdatedAt.present
          ? data.serverUpdatedAt.value
          : this.serverUpdatedAt,
      removedAt: data.removedAt.present ? data.removedAt.value : this.removedAt,
    );
  }

  @override
  String toString() {
    return (StringBuffer('WorkOrder(')
          ..write('id: $id, ')
          ..write('number: $number, ')
          ..write('title: $title, ')
          ..write('type: $type, ')
          ..write('priority: $priority, ')
          ..write('status: $status, ')
          ..write('equipmentId: $equipmentId, ')
          ..write('equipmentCode: $equipmentCode, ')
          ..write('equipmentName: $equipmentName, ')
          ..write('equipmentCriticality: $equipmentCriticality, ')
          ..write('areaName: $areaName, ')
          ..write('plannedStart: $plannedStart, ')
          ..write('dueAt: $dueAt, ')
          ..write('estimatedMinutes: $estimatedMinutes, ')
          ..write('assigneesJson: $assigneesJson, ')
          ..write('lotoRequired: $lotoRequired, ')
          ..write('lotoCompleted: $lotoCompleted, ')
          ..write('downtimeStart: $downtimeStart, ')
          ..write('downtimeEnd: $downtimeEnd, ')
          ..write('description: $description, ')
          ..write('symptomCodeId: $symptomCodeId, ')
          ..write('causeCodeId: $causeCodeId, ')
          ..write('remedyCodeId: $remedyCodeId, ')
          ..write('actionReport: $actionReport, ')
          ..write('machineRestartedAt: $machineRestartedAt, ')
          ..write('allowedTransitionsJson: $allowedTransitionsJson, ')
          ..write('preventivePlanName: $preventivePlanName, ')
          ..write('workRequestNumber: $workRequestNumber, ')
          ..write('tasksTotal: $tasksTotal, ')
          ..write('tasksDone: $tasksDone, ')
          ..write('serverVersion: $serverVersion, ')
          ..write('serverUpdatedAt: $serverUpdatedAt, ')
          ..write('removedAt: $removedAt')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hashAll([
    id,
    number,
    title,
    type,
    priority,
    status,
    equipmentId,
    equipmentCode,
    equipmentName,
    equipmentCriticality,
    areaName,
    plannedStart,
    dueAt,
    estimatedMinutes,
    assigneesJson,
    lotoRequired,
    lotoCompleted,
    downtimeStart,
    downtimeEnd,
    description,
    symptomCodeId,
    causeCodeId,
    remedyCodeId,
    actionReport,
    machineRestartedAt,
    allowedTransitionsJson,
    preventivePlanName,
    workRequestNumber,
    tasksTotal,
    tasksDone,
    serverVersion,
    serverUpdatedAt,
    removedAt,
  ]);
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is WorkOrder &&
          other.id == this.id &&
          other.number == this.number &&
          other.title == this.title &&
          other.type == this.type &&
          other.priority == this.priority &&
          other.status == this.status &&
          other.equipmentId == this.equipmentId &&
          other.equipmentCode == this.equipmentCode &&
          other.equipmentName == this.equipmentName &&
          other.equipmentCriticality == this.equipmentCriticality &&
          other.areaName == this.areaName &&
          other.plannedStart == this.plannedStart &&
          other.dueAt == this.dueAt &&
          other.estimatedMinutes == this.estimatedMinutes &&
          other.assigneesJson == this.assigneesJson &&
          other.lotoRequired == this.lotoRequired &&
          other.lotoCompleted == this.lotoCompleted &&
          other.downtimeStart == this.downtimeStart &&
          other.downtimeEnd == this.downtimeEnd &&
          other.description == this.description &&
          other.symptomCodeId == this.symptomCodeId &&
          other.causeCodeId == this.causeCodeId &&
          other.remedyCodeId == this.remedyCodeId &&
          other.actionReport == this.actionReport &&
          other.machineRestartedAt == this.machineRestartedAt &&
          other.allowedTransitionsJson == this.allowedTransitionsJson &&
          other.preventivePlanName == this.preventivePlanName &&
          other.workRequestNumber == this.workRequestNumber &&
          other.tasksTotal == this.tasksTotal &&
          other.tasksDone == this.tasksDone &&
          other.serverVersion == this.serverVersion &&
          other.serverUpdatedAt == this.serverUpdatedAt &&
          other.removedAt == this.removedAt);
}

class WorkOrdersCompanion extends UpdateCompanion<WorkOrder> {
  final Value<String> id;
  final Value<String> number;
  final Value<String> title;
  final Value<String> type;
  final Value<String> priority;
  final Value<String> status;
  final Value<String> equipmentId;
  final Value<String> equipmentCode;
  final Value<String> equipmentName;
  final Value<String?> equipmentCriticality;
  final Value<String?> areaName;
  final Value<DateTime?> plannedStart;
  final Value<DateTime?> dueAt;
  final Value<int?> estimatedMinutes;
  final Value<String> assigneesJson;
  final Value<bool> lotoRequired;
  final Value<bool> lotoCompleted;
  final Value<DateTime?> downtimeStart;
  final Value<DateTime?> downtimeEnd;
  final Value<String?> description;
  final Value<String?> symptomCodeId;
  final Value<String?> causeCodeId;
  final Value<String?> remedyCodeId;
  final Value<String?> actionReport;
  final Value<DateTime?> machineRestartedAt;
  final Value<String> allowedTransitionsJson;
  final Value<String?> preventivePlanName;
  final Value<String?> workRequestNumber;
  final Value<int> tasksTotal;
  final Value<int> tasksDone;
  final Value<int?> serverVersion;
  final Value<DateTime?> serverUpdatedAt;
  final Value<DateTime?> removedAt;
  final Value<int> rowid;
  const WorkOrdersCompanion({
    this.id = const Value.absent(),
    this.number = const Value.absent(),
    this.title = const Value.absent(),
    this.type = const Value.absent(),
    this.priority = const Value.absent(),
    this.status = const Value.absent(),
    this.equipmentId = const Value.absent(),
    this.equipmentCode = const Value.absent(),
    this.equipmentName = const Value.absent(),
    this.equipmentCriticality = const Value.absent(),
    this.areaName = const Value.absent(),
    this.plannedStart = const Value.absent(),
    this.dueAt = const Value.absent(),
    this.estimatedMinutes = const Value.absent(),
    this.assigneesJson = const Value.absent(),
    this.lotoRequired = const Value.absent(),
    this.lotoCompleted = const Value.absent(),
    this.downtimeStart = const Value.absent(),
    this.downtimeEnd = const Value.absent(),
    this.description = const Value.absent(),
    this.symptomCodeId = const Value.absent(),
    this.causeCodeId = const Value.absent(),
    this.remedyCodeId = const Value.absent(),
    this.actionReport = const Value.absent(),
    this.machineRestartedAt = const Value.absent(),
    this.allowedTransitionsJson = const Value.absent(),
    this.preventivePlanName = const Value.absent(),
    this.workRequestNumber = const Value.absent(),
    this.tasksTotal = const Value.absent(),
    this.tasksDone = const Value.absent(),
    this.serverVersion = const Value.absent(),
    this.serverUpdatedAt = const Value.absent(),
    this.removedAt = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  WorkOrdersCompanion.insert({
    required String id,
    required String number,
    required String title,
    required String type,
    required String priority,
    required String status,
    required String equipmentId,
    required String equipmentCode,
    required String equipmentName,
    this.equipmentCriticality = const Value.absent(),
    this.areaName = const Value.absent(),
    this.plannedStart = const Value.absent(),
    this.dueAt = const Value.absent(),
    this.estimatedMinutes = const Value.absent(),
    this.assigneesJson = const Value.absent(),
    this.lotoRequired = const Value.absent(),
    this.lotoCompleted = const Value.absent(),
    this.downtimeStart = const Value.absent(),
    this.downtimeEnd = const Value.absent(),
    this.description = const Value.absent(),
    this.symptomCodeId = const Value.absent(),
    this.causeCodeId = const Value.absent(),
    this.remedyCodeId = const Value.absent(),
    this.actionReport = const Value.absent(),
    this.machineRestartedAt = const Value.absent(),
    this.allowedTransitionsJson = const Value.absent(),
    this.preventivePlanName = const Value.absent(),
    this.workRequestNumber = const Value.absent(),
    this.tasksTotal = const Value.absent(),
    this.tasksDone = const Value.absent(),
    this.serverVersion = const Value.absent(),
    this.serverUpdatedAt = const Value.absent(),
    this.removedAt = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       number = Value(number),
       title = Value(title),
       type = Value(type),
       priority = Value(priority),
       status = Value(status),
       equipmentId = Value(equipmentId),
       equipmentCode = Value(equipmentCode),
       equipmentName = Value(equipmentName);
  static Insertable<WorkOrder> custom({
    Expression<String>? id,
    Expression<String>? number,
    Expression<String>? title,
    Expression<String>? type,
    Expression<String>? priority,
    Expression<String>? status,
    Expression<String>? equipmentId,
    Expression<String>? equipmentCode,
    Expression<String>? equipmentName,
    Expression<String>? equipmentCriticality,
    Expression<String>? areaName,
    Expression<DateTime>? plannedStart,
    Expression<DateTime>? dueAt,
    Expression<int>? estimatedMinutes,
    Expression<String>? assigneesJson,
    Expression<bool>? lotoRequired,
    Expression<bool>? lotoCompleted,
    Expression<DateTime>? downtimeStart,
    Expression<DateTime>? downtimeEnd,
    Expression<String>? description,
    Expression<String>? symptomCodeId,
    Expression<String>? causeCodeId,
    Expression<String>? remedyCodeId,
    Expression<String>? actionReport,
    Expression<DateTime>? machineRestartedAt,
    Expression<String>? allowedTransitionsJson,
    Expression<String>? preventivePlanName,
    Expression<String>? workRequestNumber,
    Expression<int>? tasksTotal,
    Expression<int>? tasksDone,
    Expression<int>? serverVersion,
    Expression<DateTime>? serverUpdatedAt,
    Expression<DateTime>? removedAt,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (number != null) 'number': number,
      if (title != null) 'title': title,
      if (type != null) 'type': type,
      if (priority != null) 'priority': priority,
      if (status != null) 'status': status,
      if (equipmentId != null) 'equipment_id': equipmentId,
      if (equipmentCode != null) 'equipment_code': equipmentCode,
      if (equipmentName != null) 'equipment_name': equipmentName,
      if (equipmentCriticality != null)
        'equipment_criticality': equipmentCriticality,
      if (areaName != null) 'area_name': areaName,
      if (plannedStart != null) 'planned_start': plannedStart,
      if (dueAt != null) 'due_at': dueAt,
      if (estimatedMinutes != null) 'estimated_minutes': estimatedMinutes,
      if (assigneesJson != null) 'assignees_json': assigneesJson,
      if (lotoRequired != null) 'loto_required': lotoRequired,
      if (lotoCompleted != null) 'loto_completed': lotoCompleted,
      if (downtimeStart != null) 'downtime_start': downtimeStart,
      if (downtimeEnd != null) 'downtime_end': downtimeEnd,
      if (description != null) 'description': description,
      if (symptomCodeId != null) 'symptom_code_id': symptomCodeId,
      if (causeCodeId != null) 'cause_code_id': causeCodeId,
      if (remedyCodeId != null) 'remedy_code_id': remedyCodeId,
      if (actionReport != null) 'action_report': actionReport,
      if (machineRestartedAt != null)
        'machine_restarted_at': machineRestartedAt,
      if (allowedTransitionsJson != null)
        'allowed_transitions_json': allowedTransitionsJson,
      if (preventivePlanName != null)
        'preventive_plan_name': preventivePlanName,
      if (workRequestNumber != null) 'work_request_number': workRequestNumber,
      if (tasksTotal != null) 'tasks_total': tasksTotal,
      if (tasksDone != null) 'tasks_done': tasksDone,
      if (serverVersion != null) 'server_version': serverVersion,
      if (serverUpdatedAt != null) 'server_updated_at': serverUpdatedAt,
      if (removedAt != null) 'removed_at': removedAt,
      if (rowid != null) 'rowid': rowid,
    });
  }

  WorkOrdersCompanion copyWith({
    Value<String>? id,
    Value<String>? number,
    Value<String>? title,
    Value<String>? type,
    Value<String>? priority,
    Value<String>? status,
    Value<String>? equipmentId,
    Value<String>? equipmentCode,
    Value<String>? equipmentName,
    Value<String?>? equipmentCriticality,
    Value<String?>? areaName,
    Value<DateTime?>? plannedStart,
    Value<DateTime?>? dueAt,
    Value<int?>? estimatedMinutes,
    Value<String>? assigneesJson,
    Value<bool>? lotoRequired,
    Value<bool>? lotoCompleted,
    Value<DateTime?>? downtimeStart,
    Value<DateTime?>? downtimeEnd,
    Value<String?>? description,
    Value<String?>? symptomCodeId,
    Value<String?>? causeCodeId,
    Value<String?>? remedyCodeId,
    Value<String?>? actionReport,
    Value<DateTime?>? machineRestartedAt,
    Value<String>? allowedTransitionsJson,
    Value<String?>? preventivePlanName,
    Value<String?>? workRequestNumber,
    Value<int>? tasksTotal,
    Value<int>? tasksDone,
    Value<int?>? serverVersion,
    Value<DateTime?>? serverUpdatedAt,
    Value<DateTime?>? removedAt,
    Value<int>? rowid,
  }) {
    return WorkOrdersCompanion(
      id: id ?? this.id,
      number: number ?? this.number,
      title: title ?? this.title,
      type: type ?? this.type,
      priority: priority ?? this.priority,
      status: status ?? this.status,
      equipmentId: equipmentId ?? this.equipmentId,
      equipmentCode: equipmentCode ?? this.equipmentCode,
      equipmentName: equipmentName ?? this.equipmentName,
      equipmentCriticality: equipmentCriticality ?? this.equipmentCriticality,
      areaName: areaName ?? this.areaName,
      plannedStart: plannedStart ?? this.plannedStart,
      dueAt: dueAt ?? this.dueAt,
      estimatedMinutes: estimatedMinutes ?? this.estimatedMinutes,
      assigneesJson: assigneesJson ?? this.assigneesJson,
      lotoRequired: lotoRequired ?? this.lotoRequired,
      lotoCompleted: lotoCompleted ?? this.lotoCompleted,
      downtimeStart: downtimeStart ?? this.downtimeStart,
      downtimeEnd: downtimeEnd ?? this.downtimeEnd,
      description: description ?? this.description,
      symptomCodeId: symptomCodeId ?? this.symptomCodeId,
      causeCodeId: causeCodeId ?? this.causeCodeId,
      remedyCodeId: remedyCodeId ?? this.remedyCodeId,
      actionReport: actionReport ?? this.actionReport,
      machineRestartedAt: machineRestartedAt ?? this.machineRestartedAt,
      allowedTransitionsJson:
          allowedTransitionsJson ?? this.allowedTransitionsJson,
      preventivePlanName: preventivePlanName ?? this.preventivePlanName,
      workRequestNumber: workRequestNumber ?? this.workRequestNumber,
      tasksTotal: tasksTotal ?? this.tasksTotal,
      tasksDone: tasksDone ?? this.tasksDone,
      serverVersion: serverVersion ?? this.serverVersion,
      serverUpdatedAt: serverUpdatedAt ?? this.serverUpdatedAt,
      removedAt: removedAt ?? this.removedAt,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (number.present) {
      map['number'] = Variable<String>(number.value);
    }
    if (title.present) {
      map['title'] = Variable<String>(title.value);
    }
    if (type.present) {
      map['type'] = Variable<String>(type.value);
    }
    if (priority.present) {
      map['priority'] = Variable<String>(priority.value);
    }
    if (status.present) {
      map['status'] = Variable<String>(status.value);
    }
    if (equipmentId.present) {
      map['equipment_id'] = Variable<String>(equipmentId.value);
    }
    if (equipmentCode.present) {
      map['equipment_code'] = Variable<String>(equipmentCode.value);
    }
    if (equipmentName.present) {
      map['equipment_name'] = Variable<String>(equipmentName.value);
    }
    if (equipmentCriticality.present) {
      map['equipment_criticality'] = Variable<String>(
        equipmentCriticality.value,
      );
    }
    if (areaName.present) {
      map['area_name'] = Variable<String>(areaName.value);
    }
    if (plannedStart.present) {
      map['planned_start'] = Variable<DateTime>(plannedStart.value);
    }
    if (dueAt.present) {
      map['due_at'] = Variable<DateTime>(dueAt.value);
    }
    if (estimatedMinutes.present) {
      map['estimated_minutes'] = Variable<int>(estimatedMinutes.value);
    }
    if (assigneesJson.present) {
      map['assignees_json'] = Variable<String>(assigneesJson.value);
    }
    if (lotoRequired.present) {
      map['loto_required'] = Variable<bool>(lotoRequired.value);
    }
    if (lotoCompleted.present) {
      map['loto_completed'] = Variable<bool>(lotoCompleted.value);
    }
    if (downtimeStart.present) {
      map['downtime_start'] = Variable<DateTime>(downtimeStart.value);
    }
    if (downtimeEnd.present) {
      map['downtime_end'] = Variable<DateTime>(downtimeEnd.value);
    }
    if (description.present) {
      map['description'] = Variable<String>(description.value);
    }
    if (symptomCodeId.present) {
      map['symptom_code_id'] = Variable<String>(symptomCodeId.value);
    }
    if (causeCodeId.present) {
      map['cause_code_id'] = Variable<String>(causeCodeId.value);
    }
    if (remedyCodeId.present) {
      map['remedy_code_id'] = Variable<String>(remedyCodeId.value);
    }
    if (actionReport.present) {
      map['action_report'] = Variable<String>(actionReport.value);
    }
    if (machineRestartedAt.present) {
      map['machine_restarted_at'] = Variable<DateTime>(
        machineRestartedAt.value,
      );
    }
    if (allowedTransitionsJson.present) {
      map['allowed_transitions_json'] = Variable<String>(
        allowedTransitionsJson.value,
      );
    }
    if (preventivePlanName.present) {
      map['preventive_plan_name'] = Variable<String>(preventivePlanName.value);
    }
    if (workRequestNumber.present) {
      map['work_request_number'] = Variable<String>(workRequestNumber.value);
    }
    if (tasksTotal.present) {
      map['tasks_total'] = Variable<int>(tasksTotal.value);
    }
    if (tasksDone.present) {
      map['tasks_done'] = Variable<int>(tasksDone.value);
    }
    if (serverVersion.present) {
      map['server_version'] = Variable<int>(serverVersion.value);
    }
    if (serverUpdatedAt.present) {
      map['server_updated_at'] = Variable<DateTime>(serverUpdatedAt.value);
    }
    if (removedAt.present) {
      map['removed_at'] = Variable<DateTime>(removedAt.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('WorkOrdersCompanion(')
          ..write('id: $id, ')
          ..write('number: $number, ')
          ..write('title: $title, ')
          ..write('type: $type, ')
          ..write('priority: $priority, ')
          ..write('status: $status, ')
          ..write('equipmentId: $equipmentId, ')
          ..write('equipmentCode: $equipmentCode, ')
          ..write('equipmentName: $equipmentName, ')
          ..write('equipmentCriticality: $equipmentCriticality, ')
          ..write('areaName: $areaName, ')
          ..write('plannedStart: $plannedStart, ')
          ..write('dueAt: $dueAt, ')
          ..write('estimatedMinutes: $estimatedMinutes, ')
          ..write('assigneesJson: $assigneesJson, ')
          ..write('lotoRequired: $lotoRequired, ')
          ..write('lotoCompleted: $lotoCompleted, ')
          ..write('downtimeStart: $downtimeStart, ')
          ..write('downtimeEnd: $downtimeEnd, ')
          ..write('description: $description, ')
          ..write('symptomCodeId: $symptomCodeId, ')
          ..write('causeCodeId: $causeCodeId, ')
          ..write('remedyCodeId: $remedyCodeId, ')
          ..write('actionReport: $actionReport, ')
          ..write('machineRestartedAt: $machineRestartedAt, ')
          ..write('allowedTransitionsJson: $allowedTransitionsJson, ')
          ..write('preventivePlanName: $preventivePlanName, ')
          ..write('workRequestNumber: $workRequestNumber, ')
          ..write('tasksTotal: $tasksTotal, ')
          ..write('tasksDone: $tasksDone, ')
          ..write('serverVersion: $serverVersion, ')
          ..write('serverUpdatedAt: $serverUpdatedAt, ')
          ..write('removedAt: $removedAt, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $WorkOrderTasksTable extends WorkOrderTasks
    with TableInfo<$WorkOrderTasksTable, WorkOrderTask> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $WorkOrderTasksTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _workOrderIdMeta = const VerificationMeta(
    'workOrderId',
  );
  @override
  late final GeneratedColumn<String> workOrderId = GeneratedColumn<String>(
    'work_order_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _positionMeta = const VerificationMeta(
    'position',
  );
  @override
  late final GeneratedColumn<int> position = GeneratedColumn<int>(
    'position',
    aliasedName,
    false,
    type: DriftSqlType.int,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _typeMeta = const VerificationMeta('type');
  @override
  late final GeneratedColumn<String> type = GeneratedColumn<String>(
    'type',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _labelMeta = const VerificationMeta('label');
  @override
  late final GeneratedColumn<String> label = GeneratedColumn<String>(
    'label',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _unitMeta = const VerificationMeta('unit');
  @override
  late final GeneratedColumn<String> unit = GeneratedColumn<String>(
    'unit',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _minValueMeta = const VerificationMeta(
    'minValue',
  );
  @override
  late final GeneratedColumn<double> minValue = GeneratedColumn<double>(
    'min_value',
    aliasedName,
    true,
    type: DriftSqlType.double,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _maxValueMeta = const VerificationMeta(
    'maxValue',
  );
  @override
  late final GeneratedColumn<double> maxValue = GeneratedColumn<double>(
    'max_value',
    aliasedName,
    true,
    type: DriftSqlType.double,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _measuredValueMeta = const VerificationMeta(
    'measuredValue',
  );
  @override
  late final GeneratedColumn<double> measuredValue = GeneratedColumn<double>(
    'measured_value',
    aliasedName,
    true,
    type: DriftSqlType.double,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _doneMeta = const VerificationMeta('done');
  @override
  late final GeneratedColumn<bool> done = GeneratedColumn<bool>(
    'done',
    aliasedName,
    false,
    type: DriftSqlType.bool,
    requiredDuringInsert: false,
    defaultConstraints: GeneratedColumn.constraintIsAlways(
      'CHECK ("done" IN (0, 1))',
    ),
    defaultValue: const Constant(false),
  );
  static const VerificationMeta _outOfRangeMeta = const VerificationMeta(
    'outOfRange',
  );
  @override
  late final GeneratedColumn<bool> outOfRange = GeneratedColumn<bool>(
    'out_of_range',
    aliasedName,
    false,
    type: DriftSqlType.bool,
    requiredDuringInsert: false,
    defaultConstraints: GeneratedColumn.constraintIsAlways(
      'CHECK ("out_of_range" IN (0, 1))',
    ),
    defaultValue: const Constant(false),
  );
  static const VerificationMeta _commentMeta = const VerificationMeta(
    'comment',
  );
  @override
  late final GeneratedColumn<String> comment = GeneratedColumn<String>(
    'comment',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _photoAttachmentIdMeta = const VerificationMeta(
    'photoAttachmentId',
  );
  @override
  late final GeneratedColumn<String> photoAttachmentId =
      GeneratedColumn<String>(
        'photo_attachment_id',
        aliasedName,
        true,
        type: DriftSqlType.string,
        requiredDuringInsert: false,
      );
  static const VerificationMeta _serverVersionMeta = const VerificationMeta(
    'serverVersion',
  );
  @override
  late final GeneratedColumn<int> serverVersion = GeneratedColumn<int>(
    'server_version',
    aliasedName,
    true,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    workOrderId,
    position,
    type,
    label,
    unit,
    minValue,
    maxValue,
    measuredValue,
    done,
    outOfRange,
    comment,
    photoAttachmentId,
    serverVersion,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'work_order_tasks';
  @override
  VerificationContext validateIntegrity(
    Insertable<WorkOrderTask> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('work_order_id')) {
      context.handle(
        _workOrderIdMeta,
        workOrderId.isAcceptableOrUnknown(
          data['work_order_id']!,
          _workOrderIdMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_workOrderIdMeta);
    }
    if (data.containsKey('position')) {
      context.handle(
        _positionMeta,
        position.isAcceptableOrUnknown(data['position']!, _positionMeta),
      );
    } else if (isInserting) {
      context.missing(_positionMeta);
    }
    if (data.containsKey('type')) {
      context.handle(
        _typeMeta,
        type.isAcceptableOrUnknown(data['type']!, _typeMeta),
      );
    } else if (isInserting) {
      context.missing(_typeMeta);
    }
    if (data.containsKey('label')) {
      context.handle(
        _labelMeta,
        label.isAcceptableOrUnknown(data['label']!, _labelMeta),
      );
    } else if (isInserting) {
      context.missing(_labelMeta);
    }
    if (data.containsKey('unit')) {
      context.handle(
        _unitMeta,
        unit.isAcceptableOrUnknown(data['unit']!, _unitMeta),
      );
    }
    if (data.containsKey('min_value')) {
      context.handle(
        _minValueMeta,
        minValue.isAcceptableOrUnknown(data['min_value']!, _minValueMeta),
      );
    }
    if (data.containsKey('max_value')) {
      context.handle(
        _maxValueMeta,
        maxValue.isAcceptableOrUnknown(data['max_value']!, _maxValueMeta),
      );
    }
    if (data.containsKey('measured_value')) {
      context.handle(
        _measuredValueMeta,
        measuredValue.isAcceptableOrUnknown(
          data['measured_value']!,
          _measuredValueMeta,
        ),
      );
    }
    if (data.containsKey('done')) {
      context.handle(
        _doneMeta,
        done.isAcceptableOrUnknown(data['done']!, _doneMeta),
      );
    }
    if (data.containsKey('out_of_range')) {
      context.handle(
        _outOfRangeMeta,
        outOfRange.isAcceptableOrUnknown(
          data['out_of_range']!,
          _outOfRangeMeta,
        ),
      );
    }
    if (data.containsKey('comment')) {
      context.handle(
        _commentMeta,
        comment.isAcceptableOrUnknown(data['comment']!, _commentMeta),
      );
    }
    if (data.containsKey('photo_attachment_id')) {
      context.handle(
        _photoAttachmentIdMeta,
        photoAttachmentId.isAcceptableOrUnknown(
          data['photo_attachment_id']!,
          _photoAttachmentIdMeta,
        ),
      );
    }
    if (data.containsKey('server_version')) {
      context.handle(
        _serverVersionMeta,
        serverVersion.isAcceptableOrUnknown(
          data['server_version']!,
          _serverVersionMeta,
        ),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  WorkOrderTask map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return WorkOrderTask(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      workOrderId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}work_order_id'],
      )!,
      position: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}position'],
      )!,
      type: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}type'],
      )!,
      label: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}label'],
      )!,
      unit: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}unit'],
      ),
      minValue: attachedDatabase.typeMapping.read(
        DriftSqlType.double,
        data['${effectivePrefix}min_value'],
      ),
      maxValue: attachedDatabase.typeMapping.read(
        DriftSqlType.double,
        data['${effectivePrefix}max_value'],
      ),
      measuredValue: attachedDatabase.typeMapping.read(
        DriftSqlType.double,
        data['${effectivePrefix}measured_value'],
      ),
      done: attachedDatabase.typeMapping.read(
        DriftSqlType.bool,
        data['${effectivePrefix}done'],
      )!,
      outOfRange: attachedDatabase.typeMapping.read(
        DriftSqlType.bool,
        data['${effectivePrefix}out_of_range'],
      )!,
      comment: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}comment'],
      ),
      photoAttachmentId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}photo_attachment_id'],
      ),
      serverVersion: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}server_version'],
      ),
    );
  }

  @override
  $WorkOrderTasksTable createAlias(String alias) {
    return $WorkOrderTasksTable(attachedDatabase, alias);
  }
}

class WorkOrderTask extends DataClass implements Insertable<WorkOrderTask> {
  final String id;
  final String workOrderId;
  final int position;

  /// CHECK, MEASURE ou PHOTO.
  final String type;
  final String label;
  final String? unit;
  final double? minValue;
  final double? maxValue;
  final double? measuredValue;
  final bool done;
  final bool outOfRange;
  final String? comment;
  final String? photoAttachmentId;
  final int? serverVersion;
  const WorkOrderTask({
    required this.id,
    required this.workOrderId,
    required this.position,
    required this.type,
    required this.label,
    this.unit,
    this.minValue,
    this.maxValue,
    this.measuredValue,
    required this.done,
    required this.outOfRange,
    this.comment,
    this.photoAttachmentId,
    this.serverVersion,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['work_order_id'] = Variable<String>(workOrderId);
    map['position'] = Variable<int>(position);
    map['type'] = Variable<String>(type);
    map['label'] = Variable<String>(label);
    if (!nullToAbsent || unit != null) {
      map['unit'] = Variable<String>(unit);
    }
    if (!nullToAbsent || minValue != null) {
      map['min_value'] = Variable<double>(minValue);
    }
    if (!nullToAbsent || maxValue != null) {
      map['max_value'] = Variable<double>(maxValue);
    }
    if (!nullToAbsent || measuredValue != null) {
      map['measured_value'] = Variable<double>(measuredValue);
    }
    map['done'] = Variable<bool>(done);
    map['out_of_range'] = Variable<bool>(outOfRange);
    if (!nullToAbsent || comment != null) {
      map['comment'] = Variable<String>(comment);
    }
    if (!nullToAbsent || photoAttachmentId != null) {
      map['photo_attachment_id'] = Variable<String>(photoAttachmentId);
    }
    if (!nullToAbsent || serverVersion != null) {
      map['server_version'] = Variable<int>(serverVersion);
    }
    return map;
  }

  WorkOrderTasksCompanion toCompanion(bool nullToAbsent) {
    return WorkOrderTasksCompanion(
      id: Value(id),
      workOrderId: Value(workOrderId),
      position: Value(position),
      type: Value(type),
      label: Value(label),
      unit: unit == null && nullToAbsent ? const Value.absent() : Value(unit),
      minValue: minValue == null && nullToAbsent
          ? const Value.absent()
          : Value(minValue),
      maxValue: maxValue == null && nullToAbsent
          ? const Value.absent()
          : Value(maxValue),
      measuredValue: measuredValue == null && nullToAbsent
          ? const Value.absent()
          : Value(measuredValue),
      done: Value(done),
      outOfRange: Value(outOfRange),
      comment: comment == null && nullToAbsent
          ? const Value.absent()
          : Value(comment),
      photoAttachmentId: photoAttachmentId == null && nullToAbsent
          ? const Value.absent()
          : Value(photoAttachmentId),
      serverVersion: serverVersion == null && nullToAbsent
          ? const Value.absent()
          : Value(serverVersion),
    );
  }

  factory WorkOrderTask.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return WorkOrderTask(
      id: serializer.fromJson<String>(json['id']),
      workOrderId: serializer.fromJson<String>(json['workOrderId']),
      position: serializer.fromJson<int>(json['position']),
      type: serializer.fromJson<String>(json['type']),
      label: serializer.fromJson<String>(json['label']),
      unit: serializer.fromJson<String?>(json['unit']),
      minValue: serializer.fromJson<double?>(json['minValue']),
      maxValue: serializer.fromJson<double?>(json['maxValue']),
      measuredValue: serializer.fromJson<double?>(json['measuredValue']),
      done: serializer.fromJson<bool>(json['done']),
      outOfRange: serializer.fromJson<bool>(json['outOfRange']),
      comment: serializer.fromJson<String?>(json['comment']),
      photoAttachmentId: serializer.fromJson<String?>(
        json['photoAttachmentId'],
      ),
      serverVersion: serializer.fromJson<int?>(json['serverVersion']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'workOrderId': serializer.toJson<String>(workOrderId),
      'position': serializer.toJson<int>(position),
      'type': serializer.toJson<String>(type),
      'label': serializer.toJson<String>(label),
      'unit': serializer.toJson<String?>(unit),
      'minValue': serializer.toJson<double?>(minValue),
      'maxValue': serializer.toJson<double?>(maxValue),
      'measuredValue': serializer.toJson<double?>(measuredValue),
      'done': serializer.toJson<bool>(done),
      'outOfRange': serializer.toJson<bool>(outOfRange),
      'comment': serializer.toJson<String?>(comment),
      'photoAttachmentId': serializer.toJson<String?>(photoAttachmentId),
      'serverVersion': serializer.toJson<int?>(serverVersion),
    };
  }

  WorkOrderTask copyWith({
    String? id,
    String? workOrderId,
    int? position,
    String? type,
    String? label,
    Value<String?> unit = const Value.absent(),
    Value<double?> minValue = const Value.absent(),
    Value<double?> maxValue = const Value.absent(),
    Value<double?> measuredValue = const Value.absent(),
    bool? done,
    bool? outOfRange,
    Value<String?> comment = const Value.absent(),
    Value<String?> photoAttachmentId = const Value.absent(),
    Value<int?> serverVersion = const Value.absent(),
  }) => WorkOrderTask(
    id: id ?? this.id,
    workOrderId: workOrderId ?? this.workOrderId,
    position: position ?? this.position,
    type: type ?? this.type,
    label: label ?? this.label,
    unit: unit.present ? unit.value : this.unit,
    minValue: minValue.present ? minValue.value : this.minValue,
    maxValue: maxValue.present ? maxValue.value : this.maxValue,
    measuredValue: measuredValue.present
        ? measuredValue.value
        : this.measuredValue,
    done: done ?? this.done,
    outOfRange: outOfRange ?? this.outOfRange,
    comment: comment.present ? comment.value : this.comment,
    photoAttachmentId: photoAttachmentId.present
        ? photoAttachmentId.value
        : this.photoAttachmentId,
    serverVersion: serverVersion.present
        ? serverVersion.value
        : this.serverVersion,
  );
  WorkOrderTask copyWithCompanion(WorkOrderTasksCompanion data) {
    return WorkOrderTask(
      id: data.id.present ? data.id.value : this.id,
      workOrderId: data.workOrderId.present
          ? data.workOrderId.value
          : this.workOrderId,
      position: data.position.present ? data.position.value : this.position,
      type: data.type.present ? data.type.value : this.type,
      label: data.label.present ? data.label.value : this.label,
      unit: data.unit.present ? data.unit.value : this.unit,
      minValue: data.minValue.present ? data.minValue.value : this.minValue,
      maxValue: data.maxValue.present ? data.maxValue.value : this.maxValue,
      measuredValue: data.measuredValue.present
          ? data.measuredValue.value
          : this.measuredValue,
      done: data.done.present ? data.done.value : this.done,
      outOfRange: data.outOfRange.present
          ? data.outOfRange.value
          : this.outOfRange,
      comment: data.comment.present ? data.comment.value : this.comment,
      photoAttachmentId: data.photoAttachmentId.present
          ? data.photoAttachmentId.value
          : this.photoAttachmentId,
      serverVersion: data.serverVersion.present
          ? data.serverVersion.value
          : this.serverVersion,
    );
  }

  @override
  String toString() {
    return (StringBuffer('WorkOrderTask(')
          ..write('id: $id, ')
          ..write('workOrderId: $workOrderId, ')
          ..write('position: $position, ')
          ..write('type: $type, ')
          ..write('label: $label, ')
          ..write('unit: $unit, ')
          ..write('minValue: $minValue, ')
          ..write('maxValue: $maxValue, ')
          ..write('measuredValue: $measuredValue, ')
          ..write('done: $done, ')
          ..write('outOfRange: $outOfRange, ')
          ..write('comment: $comment, ')
          ..write('photoAttachmentId: $photoAttachmentId, ')
          ..write('serverVersion: $serverVersion')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
    id,
    workOrderId,
    position,
    type,
    label,
    unit,
    minValue,
    maxValue,
    measuredValue,
    done,
    outOfRange,
    comment,
    photoAttachmentId,
    serverVersion,
  );
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is WorkOrderTask &&
          other.id == this.id &&
          other.workOrderId == this.workOrderId &&
          other.position == this.position &&
          other.type == this.type &&
          other.label == this.label &&
          other.unit == this.unit &&
          other.minValue == this.minValue &&
          other.maxValue == this.maxValue &&
          other.measuredValue == this.measuredValue &&
          other.done == this.done &&
          other.outOfRange == this.outOfRange &&
          other.comment == this.comment &&
          other.photoAttachmentId == this.photoAttachmentId &&
          other.serverVersion == this.serverVersion);
}

class WorkOrderTasksCompanion extends UpdateCompanion<WorkOrderTask> {
  final Value<String> id;
  final Value<String> workOrderId;
  final Value<int> position;
  final Value<String> type;
  final Value<String> label;
  final Value<String?> unit;
  final Value<double?> minValue;
  final Value<double?> maxValue;
  final Value<double?> measuredValue;
  final Value<bool> done;
  final Value<bool> outOfRange;
  final Value<String?> comment;
  final Value<String?> photoAttachmentId;
  final Value<int?> serverVersion;
  final Value<int> rowid;
  const WorkOrderTasksCompanion({
    this.id = const Value.absent(),
    this.workOrderId = const Value.absent(),
    this.position = const Value.absent(),
    this.type = const Value.absent(),
    this.label = const Value.absent(),
    this.unit = const Value.absent(),
    this.minValue = const Value.absent(),
    this.maxValue = const Value.absent(),
    this.measuredValue = const Value.absent(),
    this.done = const Value.absent(),
    this.outOfRange = const Value.absent(),
    this.comment = const Value.absent(),
    this.photoAttachmentId = const Value.absent(),
    this.serverVersion = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  WorkOrderTasksCompanion.insert({
    required String id,
    required String workOrderId,
    required int position,
    required String type,
    required String label,
    this.unit = const Value.absent(),
    this.minValue = const Value.absent(),
    this.maxValue = const Value.absent(),
    this.measuredValue = const Value.absent(),
    this.done = const Value.absent(),
    this.outOfRange = const Value.absent(),
    this.comment = const Value.absent(),
    this.photoAttachmentId = const Value.absent(),
    this.serverVersion = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       workOrderId = Value(workOrderId),
       position = Value(position),
       type = Value(type),
       label = Value(label);
  static Insertable<WorkOrderTask> custom({
    Expression<String>? id,
    Expression<String>? workOrderId,
    Expression<int>? position,
    Expression<String>? type,
    Expression<String>? label,
    Expression<String>? unit,
    Expression<double>? minValue,
    Expression<double>? maxValue,
    Expression<double>? measuredValue,
    Expression<bool>? done,
    Expression<bool>? outOfRange,
    Expression<String>? comment,
    Expression<String>? photoAttachmentId,
    Expression<int>? serverVersion,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (workOrderId != null) 'work_order_id': workOrderId,
      if (position != null) 'position': position,
      if (type != null) 'type': type,
      if (label != null) 'label': label,
      if (unit != null) 'unit': unit,
      if (minValue != null) 'min_value': minValue,
      if (maxValue != null) 'max_value': maxValue,
      if (measuredValue != null) 'measured_value': measuredValue,
      if (done != null) 'done': done,
      if (outOfRange != null) 'out_of_range': outOfRange,
      if (comment != null) 'comment': comment,
      if (photoAttachmentId != null) 'photo_attachment_id': photoAttachmentId,
      if (serverVersion != null) 'server_version': serverVersion,
      if (rowid != null) 'rowid': rowid,
    });
  }

  WorkOrderTasksCompanion copyWith({
    Value<String>? id,
    Value<String>? workOrderId,
    Value<int>? position,
    Value<String>? type,
    Value<String>? label,
    Value<String?>? unit,
    Value<double?>? minValue,
    Value<double?>? maxValue,
    Value<double?>? measuredValue,
    Value<bool>? done,
    Value<bool>? outOfRange,
    Value<String?>? comment,
    Value<String?>? photoAttachmentId,
    Value<int?>? serverVersion,
    Value<int>? rowid,
  }) {
    return WorkOrderTasksCompanion(
      id: id ?? this.id,
      workOrderId: workOrderId ?? this.workOrderId,
      position: position ?? this.position,
      type: type ?? this.type,
      label: label ?? this.label,
      unit: unit ?? this.unit,
      minValue: minValue ?? this.minValue,
      maxValue: maxValue ?? this.maxValue,
      measuredValue: measuredValue ?? this.measuredValue,
      done: done ?? this.done,
      outOfRange: outOfRange ?? this.outOfRange,
      comment: comment ?? this.comment,
      photoAttachmentId: photoAttachmentId ?? this.photoAttachmentId,
      serverVersion: serverVersion ?? this.serverVersion,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (workOrderId.present) {
      map['work_order_id'] = Variable<String>(workOrderId.value);
    }
    if (position.present) {
      map['position'] = Variable<int>(position.value);
    }
    if (type.present) {
      map['type'] = Variable<String>(type.value);
    }
    if (label.present) {
      map['label'] = Variable<String>(label.value);
    }
    if (unit.present) {
      map['unit'] = Variable<String>(unit.value);
    }
    if (minValue.present) {
      map['min_value'] = Variable<double>(minValue.value);
    }
    if (maxValue.present) {
      map['max_value'] = Variable<double>(maxValue.value);
    }
    if (measuredValue.present) {
      map['measured_value'] = Variable<double>(measuredValue.value);
    }
    if (done.present) {
      map['done'] = Variable<bool>(done.value);
    }
    if (outOfRange.present) {
      map['out_of_range'] = Variable<bool>(outOfRange.value);
    }
    if (comment.present) {
      map['comment'] = Variable<String>(comment.value);
    }
    if (photoAttachmentId.present) {
      map['photo_attachment_id'] = Variable<String>(photoAttachmentId.value);
    }
    if (serverVersion.present) {
      map['server_version'] = Variable<int>(serverVersion.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('WorkOrderTasksCompanion(')
          ..write('id: $id, ')
          ..write('workOrderId: $workOrderId, ')
          ..write('position: $position, ')
          ..write('type: $type, ')
          ..write('label: $label, ')
          ..write('unit: $unit, ')
          ..write('minValue: $minValue, ')
          ..write('maxValue: $maxValue, ')
          ..write('measuredValue: $measuredValue, ')
          ..write('done: $done, ')
          ..write('outOfRange: $outOfRange, ')
          ..write('comment: $comment, ')
          ..write('photoAttachmentId: $photoAttachmentId, ')
          ..write('serverVersion: $serverVersion, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $LockoutStepsTable extends LockoutSteps
    with TableInfo<$LockoutStepsTable, LockoutStep> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $LockoutStepsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _workOrderIdMeta = const VerificationMeta(
    'workOrderId',
  );
  @override
  late final GeneratedColumn<String> workOrderId = GeneratedColumn<String>(
    'work_order_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _positionMeta = const VerificationMeta(
    'position',
  );
  @override
  late final GeneratedColumn<int> position = GeneratedColumn<int>(
    'position',
    aliasedName,
    false,
    type: DriftSqlType.int,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _labelFrMeta = const VerificationMeta(
    'labelFr',
  );
  @override
  late final GeneratedColumn<String> labelFr = GeneratedColumn<String>(
    'label_fr',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _labelArMeta = const VerificationMeta(
    'labelAr',
  );
  @override
  late final GeneratedColumn<String> labelAr = GeneratedColumn<String>(
    'label_ar',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _checkedMeta = const VerificationMeta(
    'checked',
  );
  @override
  late final GeneratedColumn<bool> checked = GeneratedColumn<bool>(
    'checked',
    aliasedName,
    false,
    type: DriftSqlType.bool,
    requiredDuringInsert: false,
    defaultConstraints: GeneratedColumn.constraintIsAlways(
      'CHECK ("checked" IN (0, 1))',
    ),
    defaultValue: const Constant(false),
  );
  static const VerificationMeta _checkedAtMeta = const VerificationMeta(
    'checkedAt',
  );
  @override
  late final GeneratedColumn<DateTime> checkedAt = GeneratedColumn<DateTime>(
    'checked_at',
    aliasedName,
    true,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: false,
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    workOrderId,
    position,
    labelFr,
    labelAr,
    checked,
    checkedAt,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'lockout_steps';
  @override
  VerificationContext validateIntegrity(
    Insertable<LockoutStep> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('work_order_id')) {
      context.handle(
        _workOrderIdMeta,
        workOrderId.isAcceptableOrUnknown(
          data['work_order_id']!,
          _workOrderIdMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_workOrderIdMeta);
    }
    if (data.containsKey('position')) {
      context.handle(
        _positionMeta,
        position.isAcceptableOrUnknown(data['position']!, _positionMeta),
      );
    } else if (isInserting) {
      context.missing(_positionMeta);
    }
    if (data.containsKey('label_fr')) {
      context.handle(
        _labelFrMeta,
        labelFr.isAcceptableOrUnknown(data['label_fr']!, _labelFrMeta),
      );
    } else if (isInserting) {
      context.missing(_labelFrMeta);
    }
    if (data.containsKey('label_ar')) {
      context.handle(
        _labelArMeta,
        labelAr.isAcceptableOrUnknown(data['label_ar']!, _labelArMeta),
      );
    }
    if (data.containsKey('checked')) {
      context.handle(
        _checkedMeta,
        checked.isAcceptableOrUnknown(data['checked']!, _checkedMeta),
      );
    }
    if (data.containsKey('checked_at')) {
      context.handle(
        _checkedAtMeta,
        checkedAt.isAcceptableOrUnknown(data['checked_at']!, _checkedAtMeta),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  LockoutStep map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return LockoutStep(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      workOrderId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}work_order_id'],
      )!,
      position: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}position'],
      )!,
      labelFr: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}label_fr'],
      )!,
      labelAr: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}label_ar'],
      ),
      checked: attachedDatabase.typeMapping.read(
        DriftSqlType.bool,
        data['${effectivePrefix}checked'],
      )!,
      checkedAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}checked_at'],
      ),
    );
  }

  @override
  $LockoutStepsTable createAlias(String alias) {
    return $LockoutStepsTable(attachedDatabase, alias);
  }
}

class LockoutStep extends DataClass implements Insertable<LockoutStep> {
  final String id;
  final String workOrderId;
  final int position;
  final String labelFr;
  final String? labelAr;
  final bool checked;
  final DateTime? checkedAt;
  const LockoutStep({
    required this.id,
    required this.workOrderId,
    required this.position,
    required this.labelFr,
    this.labelAr,
    required this.checked,
    this.checkedAt,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['work_order_id'] = Variable<String>(workOrderId);
    map['position'] = Variable<int>(position);
    map['label_fr'] = Variable<String>(labelFr);
    if (!nullToAbsent || labelAr != null) {
      map['label_ar'] = Variable<String>(labelAr);
    }
    map['checked'] = Variable<bool>(checked);
    if (!nullToAbsent || checkedAt != null) {
      map['checked_at'] = Variable<DateTime>(checkedAt);
    }
    return map;
  }

  LockoutStepsCompanion toCompanion(bool nullToAbsent) {
    return LockoutStepsCompanion(
      id: Value(id),
      workOrderId: Value(workOrderId),
      position: Value(position),
      labelFr: Value(labelFr),
      labelAr: labelAr == null && nullToAbsent
          ? const Value.absent()
          : Value(labelAr),
      checked: Value(checked),
      checkedAt: checkedAt == null && nullToAbsent
          ? const Value.absent()
          : Value(checkedAt),
    );
  }

  factory LockoutStep.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return LockoutStep(
      id: serializer.fromJson<String>(json['id']),
      workOrderId: serializer.fromJson<String>(json['workOrderId']),
      position: serializer.fromJson<int>(json['position']),
      labelFr: serializer.fromJson<String>(json['labelFr']),
      labelAr: serializer.fromJson<String?>(json['labelAr']),
      checked: serializer.fromJson<bool>(json['checked']),
      checkedAt: serializer.fromJson<DateTime?>(json['checkedAt']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'workOrderId': serializer.toJson<String>(workOrderId),
      'position': serializer.toJson<int>(position),
      'labelFr': serializer.toJson<String>(labelFr),
      'labelAr': serializer.toJson<String?>(labelAr),
      'checked': serializer.toJson<bool>(checked),
      'checkedAt': serializer.toJson<DateTime?>(checkedAt),
    };
  }

  LockoutStep copyWith({
    String? id,
    String? workOrderId,
    int? position,
    String? labelFr,
    Value<String?> labelAr = const Value.absent(),
    bool? checked,
    Value<DateTime?> checkedAt = const Value.absent(),
  }) => LockoutStep(
    id: id ?? this.id,
    workOrderId: workOrderId ?? this.workOrderId,
    position: position ?? this.position,
    labelFr: labelFr ?? this.labelFr,
    labelAr: labelAr.present ? labelAr.value : this.labelAr,
    checked: checked ?? this.checked,
    checkedAt: checkedAt.present ? checkedAt.value : this.checkedAt,
  );
  LockoutStep copyWithCompanion(LockoutStepsCompanion data) {
    return LockoutStep(
      id: data.id.present ? data.id.value : this.id,
      workOrderId: data.workOrderId.present
          ? data.workOrderId.value
          : this.workOrderId,
      position: data.position.present ? data.position.value : this.position,
      labelFr: data.labelFr.present ? data.labelFr.value : this.labelFr,
      labelAr: data.labelAr.present ? data.labelAr.value : this.labelAr,
      checked: data.checked.present ? data.checked.value : this.checked,
      checkedAt: data.checkedAt.present ? data.checkedAt.value : this.checkedAt,
    );
  }

  @override
  String toString() {
    return (StringBuffer('LockoutStep(')
          ..write('id: $id, ')
          ..write('workOrderId: $workOrderId, ')
          ..write('position: $position, ')
          ..write('labelFr: $labelFr, ')
          ..write('labelAr: $labelAr, ')
          ..write('checked: $checked, ')
          ..write('checkedAt: $checkedAt')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
    id,
    workOrderId,
    position,
    labelFr,
    labelAr,
    checked,
    checkedAt,
  );
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is LockoutStep &&
          other.id == this.id &&
          other.workOrderId == this.workOrderId &&
          other.position == this.position &&
          other.labelFr == this.labelFr &&
          other.labelAr == this.labelAr &&
          other.checked == this.checked &&
          other.checkedAt == this.checkedAt);
}

class LockoutStepsCompanion extends UpdateCompanion<LockoutStep> {
  final Value<String> id;
  final Value<String> workOrderId;
  final Value<int> position;
  final Value<String> labelFr;
  final Value<String?> labelAr;
  final Value<bool> checked;
  final Value<DateTime?> checkedAt;
  final Value<int> rowid;
  const LockoutStepsCompanion({
    this.id = const Value.absent(),
    this.workOrderId = const Value.absent(),
    this.position = const Value.absent(),
    this.labelFr = const Value.absent(),
    this.labelAr = const Value.absent(),
    this.checked = const Value.absent(),
    this.checkedAt = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  LockoutStepsCompanion.insert({
    required String id,
    required String workOrderId,
    required int position,
    required String labelFr,
    this.labelAr = const Value.absent(),
    this.checked = const Value.absent(),
    this.checkedAt = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       workOrderId = Value(workOrderId),
       position = Value(position),
       labelFr = Value(labelFr);
  static Insertable<LockoutStep> custom({
    Expression<String>? id,
    Expression<String>? workOrderId,
    Expression<int>? position,
    Expression<String>? labelFr,
    Expression<String>? labelAr,
    Expression<bool>? checked,
    Expression<DateTime>? checkedAt,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (workOrderId != null) 'work_order_id': workOrderId,
      if (position != null) 'position': position,
      if (labelFr != null) 'label_fr': labelFr,
      if (labelAr != null) 'label_ar': labelAr,
      if (checked != null) 'checked': checked,
      if (checkedAt != null) 'checked_at': checkedAt,
      if (rowid != null) 'rowid': rowid,
    });
  }

  LockoutStepsCompanion copyWith({
    Value<String>? id,
    Value<String>? workOrderId,
    Value<int>? position,
    Value<String>? labelFr,
    Value<String?>? labelAr,
    Value<bool>? checked,
    Value<DateTime?>? checkedAt,
    Value<int>? rowid,
  }) {
    return LockoutStepsCompanion(
      id: id ?? this.id,
      workOrderId: workOrderId ?? this.workOrderId,
      position: position ?? this.position,
      labelFr: labelFr ?? this.labelFr,
      labelAr: labelAr ?? this.labelAr,
      checked: checked ?? this.checked,
      checkedAt: checkedAt ?? this.checkedAt,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (workOrderId.present) {
      map['work_order_id'] = Variable<String>(workOrderId.value);
    }
    if (position.present) {
      map['position'] = Variable<int>(position.value);
    }
    if (labelFr.present) {
      map['label_fr'] = Variable<String>(labelFr.value);
    }
    if (labelAr.present) {
      map['label_ar'] = Variable<String>(labelAr.value);
    }
    if (checked.present) {
      map['checked'] = Variable<bool>(checked.value);
    }
    if (checkedAt.present) {
      map['checked_at'] = Variable<DateTime>(checkedAt.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('LockoutStepsCompanion(')
          ..write('id: $id, ')
          ..write('workOrderId: $workOrderId, ')
          ..write('position: $position, ')
          ..write('labelFr: $labelFr, ')
          ..write('labelAr: $labelAr, ')
          ..write('checked: $checked, ')
          ..write('checkedAt: $checkedAt, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $LaborEntriesTable extends LaborEntries
    with TableInfo<$LaborEntriesTable, LaborEntry> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $LaborEntriesTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _workOrderIdMeta = const VerificationMeta(
    'workOrderId',
  );
  @override
  late final GeneratedColumn<String> workOrderId = GeneratedColumn<String>(
    'work_order_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _technicianIdMeta = const VerificationMeta(
    'technicianId',
  );
  @override
  late final GeneratedColumn<String> technicianId = GeneratedColumn<String>(
    'technician_id',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _technicianNameMeta = const VerificationMeta(
    'technicianName',
  );
  @override
  late final GeneratedColumn<String> technicianName = GeneratedColumn<String>(
    'technician_name',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _startedAtMeta = const VerificationMeta(
    'startedAt',
  );
  @override
  late final GeneratedColumn<DateTime> startedAt = GeneratedColumn<DateTime>(
    'started_at',
    aliasedName,
    false,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _finishedAtMeta = const VerificationMeta(
    'finishedAt',
  );
  @override
  late final GeneratedColumn<DateTime> finishedAt = GeneratedColumn<DateTime>(
    'finished_at',
    aliasedName,
    true,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _notesMeta = const VerificationMeta('notes');
  @override
  late final GeneratedColumn<String> notes = GeneratedColumn<String>(
    'notes',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _pendingMeta = const VerificationMeta(
    'pending',
  );
  @override
  late final GeneratedColumn<bool> pending = GeneratedColumn<bool>(
    'pending',
    aliasedName,
    false,
    type: DriftSqlType.bool,
    requiredDuringInsert: false,
    defaultConstraints: GeneratedColumn.constraintIsAlways(
      'CHECK ("pending" IN (0, 1))',
    ),
    defaultValue: const Constant(false),
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    workOrderId,
    technicianId,
    technicianName,
    startedAt,
    finishedAt,
    notes,
    pending,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'labor_entries';
  @override
  VerificationContext validateIntegrity(
    Insertable<LaborEntry> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('work_order_id')) {
      context.handle(
        _workOrderIdMeta,
        workOrderId.isAcceptableOrUnknown(
          data['work_order_id']!,
          _workOrderIdMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_workOrderIdMeta);
    }
    if (data.containsKey('technician_id')) {
      context.handle(
        _technicianIdMeta,
        technicianId.isAcceptableOrUnknown(
          data['technician_id']!,
          _technicianIdMeta,
        ),
      );
    }
    if (data.containsKey('technician_name')) {
      context.handle(
        _technicianNameMeta,
        technicianName.isAcceptableOrUnknown(
          data['technician_name']!,
          _technicianNameMeta,
        ),
      );
    }
    if (data.containsKey('started_at')) {
      context.handle(
        _startedAtMeta,
        startedAt.isAcceptableOrUnknown(data['started_at']!, _startedAtMeta),
      );
    } else if (isInserting) {
      context.missing(_startedAtMeta);
    }
    if (data.containsKey('finished_at')) {
      context.handle(
        _finishedAtMeta,
        finishedAt.isAcceptableOrUnknown(data['finished_at']!, _finishedAtMeta),
      );
    }
    if (data.containsKey('notes')) {
      context.handle(
        _notesMeta,
        notes.isAcceptableOrUnknown(data['notes']!, _notesMeta),
      );
    }
    if (data.containsKey('pending')) {
      context.handle(
        _pendingMeta,
        pending.isAcceptableOrUnknown(data['pending']!, _pendingMeta),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  LaborEntry map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return LaborEntry(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      workOrderId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}work_order_id'],
      )!,
      technicianId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}technician_id'],
      ),
      technicianName: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}technician_name'],
      ),
      startedAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}started_at'],
      )!,
      finishedAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}finished_at'],
      ),
      notes: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}notes'],
      ),
      pending: attachedDatabase.typeMapping.read(
        DriftSqlType.bool,
        data['${effectivePrefix}pending'],
      )!,
    );
  }

  @override
  $LaborEntriesTable createAlias(String alias) {
    return $LaborEntriesTable(attachedDatabase, alias);
  }
}

class LaborEntry extends DataClass implements Insertable<LaborEntry> {
  final String id;
  final String workOrderId;
  final String? technicianId;
  final String? technicianName;
  final DateTime startedAt;

  /// Null : chronomètre en cours sur le téléphone.
  final DateTime? finishedAt;
  final String? notes;
  final bool pending;
  const LaborEntry({
    required this.id,
    required this.workOrderId,
    this.technicianId,
    this.technicianName,
    required this.startedAt,
    this.finishedAt,
    this.notes,
    required this.pending,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['work_order_id'] = Variable<String>(workOrderId);
    if (!nullToAbsent || technicianId != null) {
      map['technician_id'] = Variable<String>(technicianId);
    }
    if (!nullToAbsent || technicianName != null) {
      map['technician_name'] = Variable<String>(technicianName);
    }
    map['started_at'] = Variable<DateTime>(startedAt);
    if (!nullToAbsent || finishedAt != null) {
      map['finished_at'] = Variable<DateTime>(finishedAt);
    }
    if (!nullToAbsent || notes != null) {
      map['notes'] = Variable<String>(notes);
    }
    map['pending'] = Variable<bool>(pending);
    return map;
  }

  LaborEntriesCompanion toCompanion(bool nullToAbsent) {
    return LaborEntriesCompanion(
      id: Value(id),
      workOrderId: Value(workOrderId),
      technicianId: technicianId == null && nullToAbsent
          ? const Value.absent()
          : Value(technicianId),
      technicianName: technicianName == null && nullToAbsent
          ? const Value.absent()
          : Value(technicianName),
      startedAt: Value(startedAt),
      finishedAt: finishedAt == null && nullToAbsent
          ? const Value.absent()
          : Value(finishedAt),
      notes: notes == null && nullToAbsent
          ? const Value.absent()
          : Value(notes),
      pending: Value(pending),
    );
  }

  factory LaborEntry.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return LaborEntry(
      id: serializer.fromJson<String>(json['id']),
      workOrderId: serializer.fromJson<String>(json['workOrderId']),
      technicianId: serializer.fromJson<String?>(json['technicianId']),
      technicianName: serializer.fromJson<String?>(json['technicianName']),
      startedAt: serializer.fromJson<DateTime>(json['startedAt']),
      finishedAt: serializer.fromJson<DateTime?>(json['finishedAt']),
      notes: serializer.fromJson<String?>(json['notes']),
      pending: serializer.fromJson<bool>(json['pending']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'workOrderId': serializer.toJson<String>(workOrderId),
      'technicianId': serializer.toJson<String?>(technicianId),
      'technicianName': serializer.toJson<String?>(technicianName),
      'startedAt': serializer.toJson<DateTime>(startedAt),
      'finishedAt': serializer.toJson<DateTime?>(finishedAt),
      'notes': serializer.toJson<String?>(notes),
      'pending': serializer.toJson<bool>(pending),
    };
  }

  LaborEntry copyWith({
    String? id,
    String? workOrderId,
    Value<String?> technicianId = const Value.absent(),
    Value<String?> technicianName = const Value.absent(),
    DateTime? startedAt,
    Value<DateTime?> finishedAt = const Value.absent(),
    Value<String?> notes = const Value.absent(),
    bool? pending,
  }) => LaborEntry(
    id: id ?? this.id,
    workOrderId: workOrderId ?? this.workOrderId,
    technicianId: technicianId.present ? technicianId.value : this.technicianId,
    technicianName: technicianName.present
        ? technicianName.value
        : this.technicianName,
    startedAt: startedAt ?? this.startedAt,
    finishedAt: finishedAt.present ? finishedAt.value : this.finishedAt,
    notes: notes.present ? notes.value : this.notes,
    pending: pending ?? this.pending,
  );
  LaborEntry copyWithCompanion(LaborEntriesCompanion data) {
    return LaborEntry(
      id: data.id.present ? data.id.value : this.id,
      workOrderId: data.workOrderId.present
          ? data.workOrderId.value
          : this.workOrderId,
      technicianId: data.technicianId.present
          ? data.technicianId.value
          : this.technicianId,
      technicianName: data.technicianName.present
          ? data.technicianName.value
          : this.technicianName,
      startedAt: data.startedAt.present ? data.startedAt.value : this.startedAt,
      finishedAt: data.finishedAt.present
          ? data.finishedAt.value
          : this.finishedAt,
      notes: data.notes.present ? data.notes.value : this.notes,
      pending: data.pending.present ? data.pending.value : this.pending,
    );
  }

  @override
  String toString() {
    return (StringBuffer('LaborEntry(')
          ..write('id: $id, ')
          ..write('workOrderId: $workOrderId, ')
          ..write('technicianId: $technicianId, ')
          ..write('technicianName: $technicianName, ')
          ..write('startedAt: $startedAt, ')
          ..write('finishedAt: $finishedAt, ')
          ..write('notes: $notes, ')
          ..write('pending: $pending')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
    id,
    workOrderId,
    technicianId,
    technicianName,
    startedAt,
    finishedAt,
    notes,
    pending,
  );
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is LaborEntry &&
          other.id == this.id &&
          other.workOrderId == this.workOrderId &&
          other.technicianId == this.technicianId &&
          other.technicianName == this.technicianName &&
          other.startedAt == this.startedAt &&
          other.finishedAt == this.finishedAt &&
          other.notes == this.notes &&
          other.pending == this.pending);
}

class LaborEntriesCompanion extends UpdateCompanion<LaborEntry> {
  final Value<String> id;
  final Value<String> workOrderId;
  final Value<String?> technicianId;
  final Value<String?> technicianName;
  final Value<DateTime> startedAt;
  final Value<DateTime?> finishedAt;
  final Value<String?> notes;
  final Value<bool> pending;
  final Value<int> rowid;
  const LaborEntriesCompanion({
    this.id = const Value.absent(),
    this.workOrderId = const Value.absent(),
    this.technicianId = const Value.absent(),
    this.technicianName = const Value.absent(),
    this.startedAt = const Value.absent(),
    this.finishedAt = const Value.absent(),
    this.notes = const Value.absent(),
    this.pending = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  LaborEntriesCompanion.insert({
    required String id,
    required String workOrderId,
    this.technicianId = const Value.absent(),
    this.technicianName = const Value.absent(),
    required DateTime startedAt,
    this.finishedAt = const Value.absent(),
    this.notes = const Value.absent(),
    this.pending = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       workOrderId = Value(workOrderId),
       startedAt = Value(startedAt);
  static Insertable<LaborEntry> custom({
    Expression<String>? id,
    Expression<String>? workOrderId,
    Expression<String>? technicianId,
    Expression<String>? technicianName,
    Expression<DateTime>? startedAt,
    Expression<DateTime>? finishedAt,
    Expression<String>? notes,
    Expression<bool>? pending,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (workOrderId != null) 'work_order_id': workOrderId,
      if (technicianId != null) 'technician_id': technicianId,
      if (technicianName != null) 'technician_name': technicianName,
      if (startedAt != null) 'started_at': startedAt,
      if (finishedAt != null) 'finished_at': finishedAt,
      if (notes != null) 'notes': notes,
      if (pending != null) 'pending': pending,
      if (rowid != null) 'rowid': rowid,
    });
  }

  LaborEntriesCompanion copyWith({
    Value<String>? id,
    Value<String>? workOrderId,
    Value<String?>? technicianId,
    Value<String?>? technicianName,
    Value<DateTime>? startedAt,
    Value<DateTime?>? finishedAt,
    Value<String?>? notes,
    Value<bool>? pending,
    Value<int>? rowid,
  }) {
    return LaborEntriesCompanion(
      id: id ?? this.id,
      workOrderId: workOrderId ?? this.workOrderId,
      technicianId: technicianId ?? this.technicianId,
      technicianName: technicianName ?? this.technicianName,
      startedAt: startedAt ?? this.startedAt,
      finishedAt: finishedAt ?? this.finishedAt,
      notes: notes ?? this.notes,
      pending: pending ?? this.pending,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (workOrderId.present) {
      map['work_order_id'] = Variable<String>(workOrderId.value);
    }
    if (technicianId.present) {
      map['technician_id'] = Variable<String>(technicianId.value);
    }
    if (technicianName.present) {
      map['technician_name'] = Variable<String>(technicianName.value);
    }
    if (startedAt.present) {
      map['started_at'] = Variable<DateTime>(startedAt.value);
    }
    if (finishedAt.present) {
      map['finished_at'] = Variable<DateTime>(finishedAt.value);
    }
    if (notes.present) {
      map['notes'] = Variable<String>(notes.value);
    }
    if (pending.present) {
      map['pending'] = Variable<bool>(pending.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('LaborEntriesCompanion(')
          ..write('id: $id, ')
          ..write('workOrderId: $workOrderId, ')
          ..write('technicianId: $technicianId, ')
          ..write('technicianName: $technicianName, ')
          ..write('startedAt: $startedAt, ')
          ..write('finishedAt: $finishedAt, ')
          ..write('notes: $notes, ')
          ..write('pending: $pending, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $AttachmentsTable extends Attachments
    with TableInfo<$AttachmentsTable, Attachment> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $AttachmentsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _workOrderIdMeta = const VerificationMeta(
    'workOrderId',
  );
  @override
  late final GeneratedColumn<String> workOrderId = GeneratedColumn<String>(
    'work_order_id',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _workRequestIdMeta = const VerificationMeta(
    'workRequestId',
  );
  @override
  late final GeneratedColumn<String> workRequestId = GeneratedColumn<String>(
    'work_request_id',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _taskIdMeta = const VerificationMeta('taskId');
  @override
  late final GeneratedColumn<String> taskId = GeneratedColumn<String>(
    'task_id',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _kindMeta = const VerificationMeta('kind');
  @override
  late final GeneratedColumn<String> kind = GeneratedColumn<String>(
    'kind',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _fileNameMeta = const VerificationMeta(
    'fileName',
  );
  @override
  late final GeneratedColumn<String> fileName = GeneratedColumn<String>(
    'file_name',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _localPathMeta = const VerificationMeta(
    'localPath',
  );
  @override
  late final GeneratedColumn<String> localPath = GeneratedColumn<String>(
    'local_path',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _sizeBytesMeta = const VerificationMeta(
    'sizeBytes',
  );
  @override
  late final GeneratedColumn<int> sizeBytes = GeneratedColumn<int>(
    'size_bytes',
    aliasedName,
    true,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _uploadedMeta = const VerificationMeta(
    'uploaded',
  );
  @override
  late final GeneratedColumn<bool> uploaded = GeneratedColumn<bool>(
    'uploaded',
    aliasedName,
    false,
    type: DriftSqlType.bool,
    requiredDuringInsert: false,
    defaultConstraints: GeneratedColumn.constraintIsAlways(
      'CHECK ("uploaded" IN (0, 1))',
    ),
    defaultValue: const Constant(true),
  );
  static const VerificationMeta _createdAtMeta = const VerificationMeta(
    'createdAt',
  );
  @override
  late final GeneratedColumn<DateTime> createdAt = GeneratedColumn<DateTime>(
    'created_at',
    aliasedName,
    false,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: true,
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    workOrderId,
    workRequestId,
    taskId,
    kind,
    fileName,
    localPath,
    sizeBytes,
    uploaded,
    createdAt,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'attachments';
  @override
  VerificationContext validateIntegrity(
    Insertable<Attachment> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('work_order_id')) {
      context.handle(
        _workOrderIdMeta,
        workOrderId.isAcceptableOrUnknown(
          data['work_order_id']!,
          _workOrderIdMeta,
        ),
      );
    }
    if (data.containsKey('work_request_id')) {
      context.handle(
        _workRequestIdMeta,
        workRequestId.isAcceptableOrUnknown(
          data['work_request_id']!,
          _workRequestIdMeta,
        ),
      );
    }
    if (data.containsKey('task_id')) {
      context.handle(
        _taskIdMeta,
        taskId.isAcceptableOrUnknown(data['task_id']!, _taskIdMeta),
      );
    }
    if (data.containsKey('kind')) {
      context.handle(
        _kindMeta,
        kind.isAcceptableOrUnknown(data['kind']!, _kindMeta),
      );
    } else if (isInserting) {
      context.missing(_kindMeta);
    }
    if (data.containsKey('file_name')) {
      context.handle(
        _fileNameMeta,
        fileName.isAcceptableOrUnknown(data['file_name']!, _fileNameMeta),
      );
    }
    if (data.containsKey('local_path')) {
      context.handle(
        _localPathMeta,
        localPath.isAcceptableOrUnknown(data['local_path']!, _localPathMeta),
      );
    }
    if (data.containsKey('size_bytes')) {
      context.handle(
        _sizeBytesMeta,
        sizeBytes.isAcceptableOrUnknown(data['size_bytes']!, _sizeBytesMeta),
      );
    }
    if (data.containsKey('uploaded')) {
      context.handle(
        _uploadedMeta,
        uploaded.isAcceptableOrUnknown(data['uploaded']!, _uploadedMeta),
      );
    }
    if (data.containsKey('created_at')) {
      context.handle(
        _createdAtMeta,
        createdAt.isAcceptableOrUnknown(data['created_at']!, _createdAtMeta),
      );
    } else if (isInserting) {
      context.missing(_createdAtMeta);
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  Attachment map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return Attachment(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      workOrderId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}work_order_id'],
      ),
      workRequestId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}work_request_id'],
      ),
      taskId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}task_id'],
      ),
      kind: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}kind'],
      )!,
      fileName: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}file_name'],
      ),
      localPath: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}local_path'],
      ),
      sizeBytes: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}size_bytes'],
      ),
      uploaded: attachedDatabase.typeMapping.read(
        DriftSqlType.bool,
        data['${effectivePrefix}uploaded'],
      )!,
      createdAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}created_at'],
      )!,
    );
  }

  @override
  $AttachmentsTable createAlias(String alias) {
    return $AttachmentsTable(attachedDatabase, alias);
  }
}

class Attachment extends DataClass implements Insertable<Attachment> {
  final String id;
  final String? workOrderId;
  final String? workRequestId;
  final String? taskId;
  final String kind;
  final String? fileName;
  final String? localPath;
  final int? sizeBytes;
  final bool uploaded;
  final DateTime createdAt;
  const Attachment({
    required this.id,
    this.workOrderId,
    this.workRequestId,
    this.taskId,
    required this.kind,
    this.fileName,
    this.localPath,
    this.sizeBytes,
    required this.uploaded,
    required this.createdAt,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    if (!nullToAbsent || workOrderId != null) {
      map['work_order_id'] = Variable<String>(workOrderId);
    }
    if (!nullToAbsent || workRequestId != null) {
      map['work_request_id'] = Variable<String>(workRequestId);
    }
    if (!nullToAbsent || taskId != null) {
      map['task_id'] = Variable<String>(taskId);
    }
    map['kind'] = Variable<String>(kind);
    if (!nullToAbsent || fileName != null) {
      map['file_name'] = Variable<String>(fileName);
    }
    if (!nullToAbsent || localPath != null) {
      map['local_path'] = Variable<String>(localPath);
    }
    if (!nullToAbsent || sizeBytes != null) {
      map['size_bytes'] = Variable<int>(sizeBytes);
    }
    map['uploaded'] = Variable<bool>(uploaded);
    map['created_at'] = Variable<DateTime>(createdAt);
    return map;
  }

  AttachmentsCompanion toCompanion(bool nullToAbsent) {
    return AttachmentsCompanion(
      id: Value(id),
      workOrderId: workOrderId == null && nullToAbsent
          ? const Value.absent()
          : Value(workOrderId),
      workRequestId: workRequestId == null && nullToAbsent
          ? const Value.absent()
          : Value(workRequestId),
      taskId: taskId == null && nullToAbsent
          ? const Value.absent()
          : Value(taskId),
      kind: Value(kind),
      fileName: fileName == null && nullToAbsent
          ? const Value.absent()
          : Value(fileName),
      localPath: localPath == null && nullToAbsent
          ? const Value.absent()
          : Value(localPath),
      sizeBytes: sizeBytes == null && nullToAbsent
          ? const Value.absent()
          : Value(sizeBytes),
      uploaded: Value(uploaded),
      createdAt: Value(createdAt),
    );
  }

  factory Attachment.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return Attachment(
      id: serializer.fromJson<String>(json['id']),
      workOrderId: serializer.fromJson<String?>(json['workOrderId']),
      workRequestId: serializer.fromJson<String?>(json['workRequestId']),
      taskId: serializer.fromJson<String?>(json['taskId']),
      kind: serializer.fromJson<String>(json['kind']),
      fileName: serializer.fromJson<String?>(json['fileName']),
      localPath: serializer.fromJson<String?>(json['localPath']),
      sizeBytes: serializer.fromJson<int?>(json['sizeBytes']),
      uploaded: serializer.fromJson<bool>(json['uploaded']),
      createdAt: serializer.fromJson<DateTime>(json['createdAt']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'workOrderId': serializer.toJson<String?>(workOrderId),
      'workRequestId': serializer.toJson<String?>(workRequestId),
      'taskId': serializer.toJson<String?>(taskId),
      'kind': serializer.toJson<String>(kind),
      'fileName': serializer.toJson<String?>(fileName),
      'localPath': serializer.toJson<String?>(localPath),
      'sizeBytes': serializer.toJson<int?>(sizeBytes),
      'uploaded': serializer.toJson<bool>(uploaded),
      'createdAt': serializer.toJson<DateTime>(createdAt),
    };
  }

  Attachment copyWith({
    String? id,
    Value<String?> workOrderId = const Value.absent(),
    Value<String?> workRequestId = const Value.absent(),
    Value<String?> taskId = const Value.absent(),
    String? kind,
    Value<String?> fileName = const Value.absent(),
    Value<String?> localPath = const Value.absent(),
    Value<int?> sizeBytes = const Value.absent(),
    bool? uploaded,
    DateTime? createdAt,
  }) => Attachment(
    id: id ?? this.id,
    workOrderId: workOrderId.present ? workOrderId.value : this.workOrderId,
    workRequestId: workRequestId.present
        ? workRequestId.value
        : this.workRequestId,
    taskId: taskId.present ? taskId.value : this.taskId,
    kind: kind ?? this.kind,
    fileName: fileName.present ? fileName.value : this.fileName,
    localPath: localPath.present ? localPath.value : this.localPath,
    sizeBytes: sizeBytes.present ? sizeBytes.value : this.sizeBytes,
    uploaded: uploaded ?? this.uploaded,
    createdAt: createdAt ?? this.createdAt,
  );
  Attachment copyWithCompanion(AttachmentsCompanion data) {
    return Attachment(
      id: data.id.present ? data.id.value : this.id,
      workOrderId: data.workOrderId.present
          ? data.workOrderId.value
          : this.workOrderId,
      workRequestId: data.workRequestId.present
          ? data.workRequestId.value
          : this.workRequestId,
      taskId: data.taskId.present ? data.taskId.value : this.taskId,
      kind: data.kind.present ? data.kind.value : this.kind,
      fileName: data.fileName.present ? data.fileName.value : this.fileName,
      localPath: data.localPath.present ? data.localPath.value : this.localPath,
      sizeBytes: data.sizeBytes.present ? data.sizeBytes.value : this.sizeBytes,
      uploaded: data.uploaded.present ? data.uploaded.value : this.uploaded,
      createdAt: data.createdAt.present ? data.createdAt.value : this.createdAt,
    );
  }

  @override
  String toString() {
    return (StringBuffer('Attachment(')
          ..write('id: $id, ')
          ..write('workOrderId: $workOrderId, ')
          ..write('workRequestId: $workRequestId, ')
          ..write('taskId: $taskId, ')
          ..write('kind: $kind, ')
          ..write('fileName: $fileName, ')
          ..write('localPath: $localPath, ')
          ..write('sizeBytes: $sizeBytes, ')
          ..write('uploaded: $uploaded, ')
          ..write('createdAt: $createdAt')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
    id,
    workOrderId,
    workRequestId,
    taskId,
    kind,
    fileName,
    localPath,
    sizeBytes,
    uploaded,
    createdAt,
  );
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is Attachment &&
          other.id == this.id &&
          other.workOrderId == this.workOrderId &&
          other.workRequestId == this.workRequestId &&
          other.taskId == this.taskId &&
          other.kind == this.kind &&
          other.fileName == this.fileName &&
          other.localPath == this.localPath &&
          other.sizeBytes == this.sizeBytes &&
          other.uploaded == this.uploaded &&
          other.createdAt == this.createdAt);
}

class AttachmentsCompanion extends UpdateCompanion<Attachment> {
  final Value<String> id;
  final Value<String?> workOrderId;
  final Value<String?> workRequestId;
  final Value<String?> taskId;
  final Value<String> kind;
  final Value<String?> fileName;
  final Value<String?> localPath;
  final Value<int?> sizeBytes;
  final Value<bool> uploaded;
  final Value<DateTime> createdAt;
  final Value<int> rowid;
  const AttachmentsCompanion({
    this.id = const Value.absent(),
    this.workOrderId = const Value.absent(),
    this.workRequestId = const Value.absent(),
    this.taskId = const Value.absent(),
    this.kind = const Value.absent(),
    this.fileName = const Value.absent(),
    this.localPath = const Value.absent(),
    this.sizeBytes = const Value.absent(),
    this.uploaded = const Value.absent(),
    this.createdAt = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  AttachmentsCompanion.insert({
    required String id,
    this.workOrderId = const Value.absent(),
    this.workRequestId = const Value.absent(),
    this.taskId = const Value.absent(),
    required String kind,
    this.fileName = const Value.absent(),
    this.localPath = const Value.absent(),
    this.sizeBytes = const Value.absent(),
    this.uploaded = const Value.absent(),
    required DateTime createdAt,
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       kind = Value(kind),
       createdAt = Value(createdAt);
  static Insertable<Attachment> custom({
    Expression<String>? id,
    Expression<String>? workOrderId,
    Expression<String>? workRequestId,
    Expression<String>? taskId,
    Expression<String>? kind,
    Expression<String>? fileName,
    Expression<String>? localPath,
    Expression<int>? sizeBytes,
    Expression<bool>? uploaded,
    Expression<DateTime>? createdAt,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (workOrderId != null) 'work_order_id': workOrderId,
      if (workRequestId != null) 'work_request_id': workRequestId,
      if (taskId != null) 'task_id': taskId,
      if (kind != null) 'kind': kind,
      if (fileName != null) 'file_name': fileName,
      if (localPath != null) 'local_path': localPath,
      if (sizeBytes != null) 'size_bytes': sizeBytes,
      if (uploaded != null) 'uploaded': uploaded,
      if (createdAt != null) 'created_at': createdAt,
      if (rowid != null) 'rowid': rowid,
    });
  }

  AttachmentsCompanion copyWith({
    Value<String>? id,
    Value<String?>? workOrderId,
    Value<String?>? workRequestId,
    Value<String?>? taskId,
    Value<String>? kind,
    Value<String?>? fileName,
    Value<String?>? localPath,
    Value<int?>? sizeBytes,
    Value<bool>? uploaded,
    Value<DateTime>? createdAt,
    Value<int>? rowid,
  }) {
    return AttachmentsCompanion(
      id: id ?? this.id,
      workOrderId: workOrderId ?? this.workOrderId,
      workRequestId: workRequestId ?? this.workRequestId,
      taskId: taskId ?? this.taskId,
      kind: kind ?? this.kind,
      fileName: fileName ?? this.fileName,
      localPath: localPath ?? this.localPath,
      sizeBytes: sizeBytes ?? this.sizeBytes,
      uploaded: uploaded ?? this.uploaded,
      createdAt: createdAt ?? this.createdAt,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (workOrderId.present) {
      map['work_order_id'] = Variable<String>(workOrderId.value);
    }
    if (workRequestId.present) {
      map['work_request_id'] = Variable<String>(workRequestId.value);
    }
    if (taskId.present) {
      map['task_id'] = Variable<String>(taskId.value);
    }
    if (kind.present) {
      map['kind'] = Variable<String>(kind.value);
    }
    if (fileName.present) {
      map['file_name'] = Variable<String>(fileName.value);
    }
    if (localPath.present) {
      map['local_path'] = Variable<String>(localPath.value);
    }
    if (sizeBytes.present) {
      map['size_bytes'] = Variable<int>(sizeBytes.value);
    }
    if (uploaded.present) {
      map['uploaded'] = Variable<bool>(uploaded.value);
    }
    if (createdAt.present) {
      map['created_at'] = Variable<DateTime>(createdAt.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('AttachmentsCompanion(')
          ..write('id: $id, ')
          ..write('workOrderId: $workOrderId, ')
          ..write('workRequestId: $workRequestId, ')
          ..write('taskId: $taskId, ')
          ..write('kind: $kind, ')
          ..write('fileName: $fileName, ')
          ..write('localPath: $localPath, ')
          ..write('sizeBytes: $sizeBytes, ')
          ..write('uploaded: $uploaded, ')
          ..write('createdAt: $createdAt, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $FailureCodesTable extends FailureCodes
    with TableInfo<$FailureCodesTable, FailureCode> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $FailureCodesTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _typeMeta = const VerificationMeta('type');
  @override
  late final GeneratedColumn<String> type = GeneratedColumn<String>(
    'type',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _codeMeta = const VerificationMeta('code');
  @override
  late final GeneratedColumn<String> code = GeneratedColumn<String>(
    'code',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _labelFrMeta = const VerificationMeta(
    'labelFr',
  );
  @override
  late final GeneratedColumn<String> labelFr = GeneratedColumn<String>(
    'label_fr',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _labelArMeta = const VerificationMeta(
    'labelAr',
  );
  @override
  late final GeneratedColumn<String> labelAr = GeneratedColumn<String>(
    'label_ar',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _equipmentFamilyMeta = const VerificationMeta(
    'equipmentFamily',
  );
  @override
  late final GeneratedColumn<String> equipmentFamily = GeneratedColumn<String>(
    'equipment_family',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    type,
    code,
    labelFr,
    labelAr,
    equipmentFamily,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'failure_codes';
  @override
  VerificationContext validateIntegrity(
    Insertable<FailureCode> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('type')) {
      context.handle(
        _typeMeta,
        type.isAcceptableOrUnknown(data['type']!, _typeMeta),
      );
    } else if (isInserting) {
      context.missing(_typeMeta);
    }
    if (data.containsKey('code')) {
      context.handle(
        _codeMeta,
        code.isAcceptableOrUnknown(data['code']!, _codeMeta),
      );
    } else if (isInserting) {
      context.missing(_codeMeta);
    }
    if (data.containsKey('label_fr')) {
      context.handle(
        _labelFrMeta,
        labelFr.isAcceptableOrUnknown(data['label_fr']!, _labelFrMeta),
      );
    } else if (isInserting) {
      context.missing(_labelFrMeta);
    }
    if (data.containsKey('label_ar')) {
      context.handle(
        _labelArMeta,
        labelAr.isAcceptableOrUnknown(data['label_ar']!, _labelArMeta),
      );
    }
    if (data.containsKey('equipment_family')) {
      context.handle(
        _equipmentFamilyMeta,
        equipmentFamily.isAcceptableOrUnknown(
          data['equipment_family']!,
          _equipmentFamilyMeta,
        ),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  FailureCode map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return FailureCode(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      type: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}type'],
      )!,
      code: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}code'],
      )!,
      labelFr: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}label_fr'],
      )!,
      labelAr: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}label_ar'],
      ),
      equipmentFamily: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}equipment_family'],
      ),
    );
  }

  @override
  $FailureCodesTable createAlias(String alias) {
    return $FailureCodesTable(attachedDatabase, alias);
  }
}

class FailureCode extends DataClass implements Insertable<FailureCode> {
  final String id;

  /// SYMPTOM, CAUSE ou REMEDY.
  final String type;
  final String code;
  final String labelFr;
  final String? labelAr;
  final String? equipmentFamily;
  const FailureCode({
    required this.id,
    required this.type,
    required this.code,
    required this.labelFr,
    this.labelAr,
    this.equipmentFamily,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['type'] = Variable<String>(type);
    map['code'] = Variable<String>(code);
    map['label_fr'] = Variable<String>(labelFr);
    if (!nullToAbsent || labelAr != null) {
      map['label_ar'] = Variable<String>(labelAr);
    }
    if (!nullToAbsent || equipmentFamily != null) {
      map['equipment_family'] = Variable<String>(equipmentFamily);
    }
    return map;
  }

  FailureCodesCompanion toCompanion(bool nullToAbsent) {
    return FailureCodesCompanion(
      id: Value(id),
      type: Value(type),
      code: Value(code),
      labelFr: Value(labelFr),
      labelAr: labelAr == null && nullToAbsent
          ? const Value.absent()
          : Value(labelAr),
      equipmentFamily: equipmentFamily == null && nullToAbsent
          ? const Value.absent()
          : Value(equipmentFamily),
    );
  }

  factory FailureCode.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return FailureCode(
      id: serializer.fromJson<String>(json['id']),
      type: serializer.fromJson<String>(json['type']),
      code: serializer.fromJson<String>(json['code']),
      labelFr: serializer.fromJson<String>(json['labelFr']),
      labelAr: serializer.fromJson<String?>(json['labelAr']),
      equipmentFamily: serializer.fromJson<String?>(json['equipmentFamily']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'type': serializer.toJson<String>(type),
      'code': serializer.toJson<String>(code),
      'labelFr': serializer.toJson<String>(labelFr),
      'labelAr': serializer.toJson<String?>(labelAr),
      'equipmentFamily': serializer.toJson<String?>(equipmentFamily),
    };
  }

  FailureCode copyWith({
    String? id,
    String? type,
    String? code,
    String? labelFr,
    Value<String?> labelAr = const Value.absent(),
    Value<String?> equipmentFamily = const Value.absent(),
  }) => FailureCode(
    id: id ?? this.id,
    type: type ?? this.type,
    code: code ?? this.code,
    labelFr: labelFr ?? this.labelFr,
    labelAr: labelAr.present ? labelAr.value : this.labelAr,
    equipmentFamily: equipmentFamily.present
        ? equipmentFamily.value
        : this.equipmentFamily,
  );
  FailureCode copyWithCompanion(FailureCodesCompanion data) {
    return FailureCode(
      id: data.id.present ? data.id.value : this.id,
      type: data.type.present ? data.type.value : this.type,
      code: data.code.present ? data.code.value : this.code,
      labelFr: data.labelFr.present ? data.labelFr.value : this.labelFr,
      labelAr: data.labelAr.present ? data.labelAr.value : this.labelAr,
      equipmentFamily: data.equipmentFamily.present
          ? data.equipmentFamily.value
          : this.equipmentFamily,
    );
  }

  @override
  String toString() {
    return (StringBuffer('FailureCode(')
          ..write('id: $id, ')
          ..write('type: $type, ')
          ..write('code: $code, ')
          ..write('labelFr: $labelFr, ')
          ..write('labelAr: $labelAr, ')
          ..write('equipmentFamily: $equipmentFamily')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode =>
      Object.hash(id, type, code, labelFr, labelAr, equipmentFamily);
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is FailureCode &&
          other.id == this.id &&
          other.type == this.type &&
          other.code == this.code &&
          other.labelFr == this.labelFr &&
          other.labelAr == this.labelAr &&
          other.equipmentFamily == this.equipmentFamily);
}

class FailureCodesCompanion extends UpdateCompanion<FailureCode> {
  final Value<String> id;
  final Value<String> type;
  final Value<String> code;
  final Value<String> labelFr;
  final Value<String?> labelAr;
  final Value<String?> equipmentFamily;
  final Value<int> rowid;
  const FailureCodesCompanion({
    this.id = const Value.absent(),
    this.type = const Value.absent(),
    this.code = const Value.absent(),
    this.labelFr = const Value.absent(),
    this.labelAr = const Value.absent(),
    this.equipmentFamily = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  FailureCodesCompanion.insert({
    required String id,
    required String type,
    required String code,
    required String labelFr,
    this.labelAr = const Value.absent(),
    this.equipmentFamily = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       type = Value(type),
       code = Value(code),
       labelFr = Value(labelFr);
  static Insertable<FailureCode> custom({
    Expression<String>? id,
    Expression<String>? type,
    Expression<String>? code,
    Expression<String>? labelFr,
    Expression<String>? labelAr,
    Expression<String>? equipmentFamily,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (type != null) 'type': type,
      if (code != null) 'code': code,
      if (labelFr != null) 'label_fr': labelFr,
      if (labelAr != null) 'label_ar': labelAr,
      if (equipmentFamily != null) 'equipment_family': equipmentFamily,
      if (rowid != null) 'rowid': rowid,
    });
  }

  FailureCodesCompanion copyWith({
    Value<String>? id,
    Value<String>? type,
    Value<String>? code,
    Value<String>? labelFr,
    Value<String?>? labelAr,
    Value<String?>? equipmentFamily,
    Value<int>? rowid,
  }) {
    return FailureCodesCompanion(
      id: id ?? this.id,
      type: type ?? this.type,
      code: code ?? this.code,
      labelFr: labelFr ?? this.labelFr,
      labelAr: labelAr ?? this.labelAr,
      equipmentFamily: equipmentFamily ?? this.equipmentFamily,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (type.present) {
      map['type'] = Variable<String>(type.value);
    }
    if (code.present) {
      map['code'] = Variable<String>(code.value);
    }
    if (labelFr.present) {
      map['label_fr'] = Variable<String>(labelFr.value);
    }
    if (labelAr.present) {
      map['label_ar'] = Variable<String>(labelAr.value);
    }
    if (equipmentFamily.present) {
      map['equipment_family'] = Variable<String>(equipmentFamily.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('FailureCodesCompanion(')
          ..write('id: $id, ')
          ..write('type: $type, ')
          ..write('code: $code, ')
          ..write('labelFr: $labelFr, ')
          ..write('labelAr: $labelAr, ')
          ..write('equipmentFamily: $equipmentFamily, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $PartsTable extends Parts with TableInfo<$PartsTable, Part> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $PartsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _referenceMeta = const VerificationMeta(
    'reference',
  );
  @override
  late final GeneratedColumn<String> reference = GeneratedColumn<String>(
    'reference',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _nameMeta = const VerificationMeta('name');
  @override
  late final GeneratedColumn<String> name = GeneratedColumn<String>(
    'name',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _unitMeta = const VerificationMeta('unit');
  @override
  late final GeneratedColumn<String> unit = GeneratedColumn<String>(
    'unit',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _quantityAvailableMeta = const VerificationMeta(
    'quantityAvailable',
  );
  @override
  late final GeneratedColumn<double> quantityAvailable =
      GeneratedColumn<double>(
        'quantity_available',
        aliasedName,
        true,
        type: DriftSqlType.double,
        requiredDuringInsert: false,
      );
  static const VerificationMeta _belowMinimumMeta = const VerificationMeta(
    'belowMinimum',
  );
  @override
  late final GeneratedColumn<bool> belowMinimum = GeneratedColumn<bool>(
    'below_minimum',
    aliasedName,
    false,
    type: DriftSqlType.bool,
    requiredDuringInsert: false,
    defaultConstraints: GeneratedColumn.constraintIsAlways(
      'CHECK ("below_minimum" IN (0, 1))',
    ),
    defaultValue: const Constant(false),
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    reference,
    name,
    unit,
    quantityAvailable,
    belowMinimum,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'parts';
  @override
  VerificationContext validateIntegrity(
    Insertable<Part> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('reference')) {
      context.handle(
        _referenceMeta,
        reference.isAcceptableOrUnknown(data['reference']!, _referenceMeta),
      );
    } else if (isInserting) {
      context.missing(_referenceMeta);
    }
    if (data.containsKey('name')) {
      context.handle(
        _nameMeta,
        name.isAcceptableOrUnknown(data['name']!, _nameMeta),
      );
    } else if (isInserting) {
      context.missing(_nameMeta);
    }
    if (data.containsKey('unit')) {
      context.handle(
        _unitMeta,
        unit.isAcceptableOrUnknown(data['unit']!, _unitMeta),
      );
    } else if (isInserting) {
      context.missing(_unitMeta);
    }
    if (data.containsKey('quantity_available')) {
      context.handle(
        _quantityAvailableMeta,
        quantityAvailable.isAcceptableOrUnknown(
          data['quantity_available']!,
          _quantityAvailableMeta,
        ),
      );
    }
    if (data.containsKey('below_minimum')) {
      context.handle(
        _belowMinimumMeta,
        belowMinimum.isAcceptableOrUnknown(
          data['below_minimum']!,
          _belowMinimumMeta,
        ),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  Part map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return Part(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      reference: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}reference'],
      )!,
      name: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}name'],
      )!,
      unit: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}unit'],
      )!,
      quantityAvailable: attachedDatabase.typeMapping.read(
        DriftSqlType.double,
        data['${effectivePrefix}quantity_available'],
      ),
      belowMinimum: attachedDatabase.typeMapping.read(
        DriftSqlType.bool,
        data['${effectivePrefix}below_minimum'],
      )!,
    );
  }

  @override
  $PartsTable createAlias(String alias) {
    return $PartsTable(attachedDatabase, alias);
  }
}

class Part extends DataClass implements Insertable<Part> {
  final String id;
  final String reference;
  final String name;
  final String unit;

  /// Disponible connu à la dernière synchro (indicatif : le stock est calculé par le serveur).
  final double? quantityAvailable;
  final bool belowMinimum;
  const Part({
    required this.id,
    required this.reference,
    required this.name,
    required this.unit,
    this.quantityAvailable,
    required this.belowMinimum,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['reference'] = Variable<String>(reference);
    map['name'] = Variable<String>(name);
    map['unit'] = Variable<String>(unit);
    if (!nullToAbsent || quantityAvailable != null) {
      map['quantity_available'] = Variable<double>(quantityAvailable);
    }
    map['below_minimum'] = Variable<bool>(belowMinimum);
    return map;
  }

  PartsCompanion toCompanion(bool nullToAbsent) {
    return PartsCompanion(
      id: Value(id),
      reference: Value(reference),
      name: Value(name),
      unit: Value(unit),
      quantityAvailable: quantityAvailable == null && nullToAbsent
          ? const Value.absent()
          : Value(quantityAvailable),
      belowMinimum: Value(belowMinimum),
    );
  }

  factory Part.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return Part(
      id: serializer.fromJson<String>(json['id']),
      reference: serializer.fromJson<String>(json['reference']),
      name: serializer.fromJson<String>(json['name']),
      unit: serializer.fromJson<String>(json['unit']),
      quantityAvailable: serializer.fromJson<double?>(
        json['quantityAvailable'],
      ),
      belowMinimum: serializer.fromJson<bool>(json['belowMinimum']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'reference': serializer.toJson<String>(reference),
      'name': serializer.toJson<String>(name),
      'unit': serializer.toJson<String>(unit),
      'quantityAvailable': serializer.toJson<double?>(quantityAvailable),
      'belowMinimum': serializer.toJson<bool>(belowMinimum),
    };
  }

  Part copyWith({
    String? id,
    String? reference,
    String? name,
    String? unit,
    Value<double?> quantityAvailable = const Value.absent(),
    bool? belowMinimum,
  }) => Part(
    id: id ?? this.id,
    reference: reference ?? this.reference,
    name: name ?? this.name,
    unit: unit ?? this.unit,
    quantityAvailable: quantityAvailable.present
        ? quantityAvailable.value
        : this.quantityAvailable,
    belowMinimum: belowMinimum ?? this.belowMinimum,
  );
  Part copyWithCompanion(PartsCompanion data) {
    return Part(
      id: data.id.present ? data.id.value : this.id,
      reference: data.reference.present ? data.reference.value : this.reference,
      name: data.name.present ? data.name.value : this.name,
      unit: data.unit.present ? data.unit.value : this.unit,
      quantityAvailable: data.quantityAvailable.present
          ? data.quantityAvailable.value
          : this.quantityAvailable,
      belowMinimum: data.belowMinimum.present
          ? data.belowMinimum.value
          : this.belowMinimum,
    );
  }

  @override
  String toString() {
    return (StringBuffer('Part(')
          ..write('id: $id, ')
          ..write('reference: $reference, ')
          ..write('name: $name, ')
          ..write('unit: $unit, ')
          ..write('quantityAvailable: $quantityAvailable, ')
          ..write('belowMinimum: $belowMinimum')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode =>
      Object.hash(id, reference, name, unit, quantityAvailable, belowMinimum);
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is Part &&
          other.id == this.id &&
          other.reference == this.reference &&
          other.name == this.name &&
          other.unit == this.unit &&
          other.quantityAvailable == this.quantityAvailable &&
          other.belowMinimum == this.belowMinimum);
}

class PartsCompanion extends UpdateCompanion<Part> {
  final Value<String> id;
  final Value<String> reference;
  final Value<String> name;
  final Value<String> unit;
  final Value<double?> quantityAvailable;
  final Value<bool> belowMinimum;
  final Value<int> rowid;
  const PartsCompanion({
    this.id = const Value.absent(),
    this.reference = const Value.absent(),
    this.name = const Value.absent(),
    this.unit = const Value.absent(),
    this.quantityAvailable = const Value.absent(),
    this.belowMinimum = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  PartsCompanion.insert({
    required String id,
    required String reference,
    required String name,
    required String unit,
    this.quantityAvailable = const Value.absent(),
    this.belowMinimum = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       reference = Value(reference),
       name = Value(name),
       unit = Value(unit);
  static Insertable<Part> custom({
    Expression<String>? id,
    Expression<String>? reference,
    Expression<String>? name,
    Expression<String>? unit,
    Expression<double>? quantityAvailable,
    Expression<bool>? belowMinimum,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (reference != null) 'reference': reference,
      if (name != null) 'name': name,
      if (unit != null) 'unit': unit,
      if (quantityAvailable != null) 'quantity_available': quantityAvailable,
      if (belowMinimum != null) 'below_minimum': belowMinimum,
      if (rowid != null) 'rowid': rowid,
    });
  }

  PartsCompanion copyWith({
    Value<String>? id,
    Value<String>? reference,
    Value<String>? name,
    Value<String>? unit,
    Value<double?>? quantityAvailable,
    Value<bool>? belowMinimum,
    Value<int>? rowid,
  }) {
    return PartsCompanion(
      id: id ?? this.id,
      reference: reference ?? this.reference,
      name: name ?? this.name,
      unit: unit ?? this.unit,
      quantityAvailable: quantityAvailable ?? this.quantityAvailable,
      belowMinimum: belowMinimum ?? this.belowMinimum,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (reference.present) {
      map['reference'] = Variable<String>(reference.value);
    }
    if (name.present) {
      map['name'] = Variable<String>(name.value);
    }
    if (unit.present) {
      map['unit'] = Variable<String>(unit.value);
    }
    if (quantityAvailable.present) {
      map['quantity_available'] = Variable<double>(quantityAvailable.value);
    }
    if (belowMinimum.present) {
      map['below_minimum'] = Variable<bool>(belowMinimum.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('PartsCompanion(')
          ..write('id: $id, ')
          ..write('reference: $reference, ')
          ..write('name: $name, ')
          ..write('unit: $unit, ')
          ..write('quantityAvailable: $quantityAvailable, ')
          ..write('belowMinimum: $belowMinimum, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $EquipmentPartsTable extends EquipmentParts
    with TableInfo<$EquipmentPartsTable, EquipmentPart> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $EquipmentPartsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _equipmentIdMeta = const VerificationMeta(
    'equipmentId',
  );
  @override
  late final GeneratedColumn<String> equipmentId = GeneratedColumn<String>(
    'equipment_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _partIdMeta = const VerificationMeta('partId');
  @override
  late final GeneratedColumn<String> partId = GeneratedColumn<String>(
    'part_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  @override
  List<GeneratedColumn> get $columns => [equipmentId, partId];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'equipment_parts';
  @override
  VerificationContext validateIntegrity(
    Insertable<EquipmentPart> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('equipment_id')) {
      context.handle(
        _equipmentIdMeta,
        equipmentId.isAcceptableOrUnknown(
          data['equipment_id']!,
          _equipmentIdMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_equipmentIdMeta);
    }
    if (data.containsKey('part_id')) {
      context.handle(
        _partIdMeta,
        partId.isAcceptableOrUnknown(data['part_id']!, _partIdMeta),
      );
    } else if (isInserting) {
      context.missing(_partIdMeta);
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {equipmentId, partId};
  @override
  EquipmentPart map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return EquipmentPart(
      equipmentId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}equipment_id'],
      )!,
      partId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}part_id'],
      )!,
    );
  }

  @override
  $EquipmentPartsTable createAlias(String alias) {
    return $EquipmentPartsTable(attachedDatabase, alias);
  }
}

class EquipmentPart extends DataClass implements Insertable<EquipmentPart> {
  final String equipmentId;
  final String partId;
  const EquipmentPart({required this.equipmentId, required this.partId});
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['equipment_id'] = Variable<String>(equipmentId);
    map['part_id'] = Variable<String>(partId);
    return map;
  }

  EquipmentPartsCompanion toCompanion(bool nullToAbsent) {
    return EquipmentPartsCompanion(
      equipmentId: Value(equipmentId),
      partId: Value(partId),
    );
  }

  factory EquipmentPart.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return EquipmentPart(
      equipmentId: serializer.fromJson<String>(json['equipmentId']),
      partId: serializer.fromJson<String>(json['partId']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'equipmentId': serializer.toJson<String>(equipmentId),
      'partId': serializer.toJson<String>(partId),
    };
  }

  EquipmentPart copyWith({String? equipmentId, String? partId}) =>
      EquipmentPart(
        equipmentId: equipmentId ?? this.equipmentId,
        partId: partId ?? this.partId,
      );
  EquipmentPart copyWithCompanion(EquipmentPartsCompanion data) {
    return EquipmentPart(
      equipmentId: data.equipmentId.present
          ? data.equipmentId.value
          : this.equipmentId,
      partId: data.partId.present ? data.partId.value : this.partId,
    );
  }

  @override
  String toString() {
    return (StringBuffer('EquipmentPart(')
          ..write('equipmentId: $equipmentId, ')
          ..write('partId: $partId')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(equipmentId, partId);
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is EquipmentPart &&
          other.equipmentId == this.equipmentId &&
          other.partId == this.partId);
}

class EquipmentPartsCompanion extends UpdateCompanion<EquipmentPart> {
  final Value<String> equipmentId;
  final Value<String> partId;
  final Value<int> rowid;
  const EquipmentPartsCompanion({
    this.equipmentId = const Value.absent(),
    this.partId = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  EquipmentPartsCompanion.insert({
    required String equipmentId,
    required String partId,
    this.rowid = const Value.absent(),
  }) : equipmentId = Value(equipmentId),
       partId = Value(partId);
  static Insertable<EquipmentPart> custom({
    Expression<String>? equipmentId,
    Expression<String>? partId,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (equipmentId != null) 'equipment_id': equipmentId,
      if (partId != null) 'part_id': partId,
      if (rowid != null) 'rowid': rowid,
    });
  }

  EquipmentPartsCompanion copyWith({
    Value<String>? equipmentId,
    Value<String>? partId,
    Value<int>? rowid,
  }) {
    return EquipmentPartsCompanion(
      equipmentId: equipmentId ?? this.equipmentId,
      partId: partId ?? this.partId,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (equipmentId.present) {
      map['equipment_id'] = Variable<String>(equipmentId.value);
    }
    if (partId.present) {
      map['part_id'] = Variable<String>(partId.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('EquipmentPartsCompanion(')
          ..write('equipmentId: $equipmentId, ')
          ..write('partId: $partId, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $WorkOrderPartLinesTable extends WorkOrderPartLines
    with TableInfo<$WorkOrderPartLinesTable, WorkOrderPartLine> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $WorkOrderPartLinesTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _workOrderIdMeta = const VerificationMeta(
    'workOrderId',
  );
  @override
  late final GeneratedColumn<String> workOrderId = GeneratedColumn<String>(
    'work_order_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _partIdMeta = const VerificationMeta('partId');
  @override
  late final GeneratedColumn<String> partId = GeneratedColumn<String>(
    'part_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _quantityReservedMeta = const VerificationMeta(
    'quantityReserved',
  );
  @override
  late final GeneratedColumn<double> quantityReserved = GeneratedColumn<double>(
    'quantity_reserved',
    aliasedName,
    false,
    type: DriftSqlType.double,
    requiredDuringInsert: false,
    defaultValue: const Constant(0),
  );
  static const VerificationMeta _quantityIssuedMeta = const VerificationMeta(
    'quantityIssued',
  );
  @override
  late final GeneratedColumn<double> quantityIssued = GeneratedColumn<double>(
    'quantity_issued',
    aliasedName,
    false,
    type: DriftSqlType.double,
    requiredDuringInsert: false,
    defaultValue: const Constant(0),
  );
  @override
  List<GeneratedColumn> get $columns => [
    workOrderId,
    partId,
    quantityReserved,
    quantityIssued,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'work_order_part_lines';
  @override
  VerificationContext validateIntegrity(
    Insertable<WorkOrderPartLine> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('work_order_id')) {
      context.handle(
        _workOrderIdMeta,
        workOrderId.isAcceptableOrUnknown(
          data['work_order_id']!,
          _workOrderIdMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_workOrderIdMeta);
    }
    if (data.containsKey('part_id')) {
      context.handle(
        _partIdMeta,
        partId.isAcceptableOrUnknown(data['part_id']!, _partIdMeta),
      );
    } else if (isInserting) {
      context.missing(_partIdMeta);
    }
    if (data.containsKey('quantity_reserved')) {
      context.handle(
        _quantityReservedMeta,
        quantityReserved.isAcceptableOrUnknown(
          data['quantity_reserved']!,
          _quantityReservedMeta,
        ),
      );
    }
    if (data.containsKey('quantity_issued')) {
      context.handle(
        _quantityIssuedMeta,
        quantityIssued.isAcceptableOrUnknown(
          data['quantity_issued']!,
          _quantityIssuedMeta,
        ),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {workOrderId, partId};
  @override
  WorkOrderPartLine map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return WorkOrderPartLine(
      workOrderId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}work_order_id'],
      )!,
      partId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}part_id'],
      )!,
      quantityReserved: attachedDatabase.typeMapping.read(
        DriftSqlType.double,
        data['${effectivePrefix}quantity_reserved'],
      )!,
      quantityIssued: attachedDatabase.typeMapping.read(
        DriftSqlType.double,
        data['${effectivePrefix}quantity_issued'],
      )!,
    );
  }

  @override
  $WorkOrderPartLinesTable createAlias(String alias) {
    return $WorkOrderPartLinesTable(attachedDatabase, alias);
  }
}

class WorkOrderPartLine extends DataClass
    implements Insertable<WorkOrderPartLine> {
  final String workOrderId;
  final String partId;
  final double quantityReserved;

  /// Sorties nettes connues du serveur.
  final double quantityIssued;
  const WorkOrderPartLine({
    required this.workOrderId,
    required this.partId,
    required this.quantityReserved,
    required this.quantityIssued,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['work_order_id'] = Variable<String>(workOrderId);
    map['part_id'] = Variable<String>(partId);
    map['quantity_reserved'] = Variable<double>(quantityReserved);
    map['quantity_issued'] = Variable<double>(quantityIssued);
    return map;
  }

  WorkOrderPartLinesCompanion toCompanion(bool nullToAbsent) {
    return WorkOrderPartLinesCompanion(
      workOrderId: Value(workOrderId),
      partId: Value(partId),
      quantityReserved: Value(quantityReserved),
      quantityIssued: Value(quantityIssued),
    );
  }

  factory WorkOrderPartLine.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return WorkOrderPartLine(
      workOrderId: serializer.fromJson<String>(json['workOrderId']),
      partId: serializer.fromJson<String>(json['partId']),
      quantityReserved: serializer.fromJson<double>(json['quantityReserved']),
      quantityIssued: serializer.fromJson<double>(json['quantityIssued']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'workOrderId': serializer.toJson<String>(workOrderId),
      'partId': serializer.toJson<String>(partId),
      'quantityReserved': serializer.toJson<double>(quantityReserved),
      'quantityIssued': serializer.toJson<double>(quantityIssued),
    };
  }

  WorkOrderPartLine copyWith({
    String? workOrderId,
    String? partId,
    double? quantityReserved,
    double? quantityIssued,
  }) => WorkOrderPartLine(
    workOrderId: workOrderId ?? this.workOrderId,
    partId: partId ?? this.partId,
    quantityReserved: quantityReserved ?? this.quantityReserved,
    quantityIssued: quantityIssued ?? this.quantityIssued,
  );
  WorkOrderPartLine copyWithCompanion(WorkOrderPartLinesCompanion data) {
    return WorkOrderPartLine(
      workOrderId: data.workOrderId.present
          ? data.workOrderId.value
          : this.workOrderId,
      partId: data.partId.present ? data.partId.value : this.partId,
      quantityReserved: data.quantityReserved.present
          ? data.quantityReserved.value
          : this.quantityReserved,
      quantityIssued: data.quantityIssued.present
          ? data.quantityIssued.value
          : this.quantityIssued,
    );
  }

  @override
  String toString() {
    return (StringBuffer('WorkOrderPartLine(')
          ..write('workOrderId: $workOrderId, ')
          ..write('partId: $partId, ')
          ..write('quantityReserved: $quantityReserved, ')
          ..write('quantityIssued: $quantityIssued')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode =>
      Object.hash(workOrderId, partId, quantityReserved, quantityIssued);
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is WorkOrderPartLine &&
          other.workOrderId == this.workOrderId &&
          other.partId == this.partId &&
          other.quantityReserved == this.quantityReserved &&
          other.quantityIssued == this.quantityIssued);
}

class WorkOrderPartLinesCompanion extends UpdateCompanion<WorkOrderPartLine> {
  final Value<String> workOrderId;
  final Value<String> partId;
  final Value<double> quantityReserved;
  final Value<double> quantityIssued;
  final Value<int> rowid;
  const WorkOrderPartLinesCompanion({
    this.workOrderId = const Value.absent(),
    this.partId = const Value.absent(),
    this.quantityReserved = const Value.absent(),
    this.quantityIssued = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  WorkOrderPartLinesCompanion.insert({
    required String workOrderId,
    required String partId,
    this.quantityReserved = const Value.absent(),
    this.quantityIssued = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : workOrderId = Value(workOrderId),
       partId = Value(partId);
  static Insertable<WorkOrderPartLine> custom({
    Expression<String>? workOrderId,
    Expression<String>? partId,
    Expression<double>? quantityReserved,
    Expression<double>? quantityIssued,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (workOrderId != null) 'work_order_id': workOrderId,
      if (partId != null) 'part_id': partId,
      if (quantityReserved != null) 'quantity_reserved': quantityReserved,
      if (quantityIssued != null) 'quantity_issued': quantityIssued,
      if (rowid != null) 'rowid': rowid,
    });
  }

  WorkOrderPartLinesCompanion copyWith({
    Value<String>? workOrderId,
    Value<String>? partId,
    Value<double>? quantityReserved,
    Value<double>? quantityIssued,
    Value<int>? rowid,
  }) {
    return WorkOrderPartLinesCompanion(
      workOrderId: workOrderId ?? this.workOrderId,
      partId: partId ?? this.partId,
      quantityReserved: quantityReserved ?? this.quantityReserved,
      quantityIssued: quantityIssued ?? this.quantityIssued,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (workOrderId.present) {
      map['work_order_id'] = Variable<String>(workOrderId.value);
    }
    if (partId.present) {
      map['part_id'] = Variable<String>(partId.value);
    }
    if (quantityReserved.present) {
      map['quantity_reserved'] = Variable<double>(quantityReserved.value);
    }
    if (quantityIssued.present) {
      map['quantity_issued'] = Variable<double>(quantityIssued.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('WorkOrderPartLinesCompanion(')
          ..write('workOrderId: $workOrderId, ')
          ..write('partId: $partId, ')
          ..write('quantityReserved: $quantityReserved, ')
          ..write('quantityIssued: $quantityIssued, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $StockMovementsTable extends StockMovements
    with TableInfo<$StockMovementsTable, StockMovement> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $StockMovementsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _workOrderIdMeta = const VerificationMeta(
    'workOrderId',
  );
  @override
  late final GeneratedColumn<String> workOrderId = GeneratedColumn<String>(
    'work_order_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _partIdMeta = const VerificationMeta('partId');
  @override
  late final GeneratedColumn<String> partId = GeneratedColumn<String>(
    'part_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _typeMeta = const VerificationMeta('type');
  @override
  late final GeneratedColumn<String> type = GeneratedColumn<String>(
    'type',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _quantityMeta = const VerificationMeta(
    'quantity',
  );
  @override
  late final GeneratedColumn<double> quantity = GeneratedColumn<double>(
    'quantity',
    aliasedName,
    false,
    type: DriftSqlType.double,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _occurredAtMeta = const VerificationMeta(
    'occurredAt',
  );
  @override
  late final GeneratedColumn<DateTime> occurredAt = GeneratedColumn<DateTime>(
    'occurred_at',
    aliasedName,
    false,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _pendingMeta = const VerificationMeta(
    'pending',
  );
  @override
  late final GeneratedColumn<bool> pending = GeneratedColumn<bool>(
    'pending',
    aliasedName,
    false,
    type: DriftSqlType.bool,
    requiredDuringInsert: false,
    defaultConstraints: GeneratedColumn.constraintIsAlways(
      'CHECK ("pending" IN (0, 1))',
    ),
    defaultValue: const Constant(true),
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    workOrderId,
    partId,
    type,
    quantity,
    occurredAt,
    pending,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'stock_movements';
  @override
  VerificationContext validateIntegrity(
    Insertable<StockMovement> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('work_order_id')) {
      context.handle(
        _workOrderIdMeta,
        workOrderId.isAcceptableOrUnknown(
          data['work_order_id']!,
          _workOrderIdMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_workOrderIdMeta);
    }
    if (data.containsKey('part_id')) {
      context.handle(
        _partIdMeta,
        partId.isAcceptableOrUnknown(data['part_id']!, _partIdMeta),
      );
    } else if (isInserting) {
      context.missing(_partIdMeta);
    }
    if (data.containsKey('type')) {
      context.handle(
        _typeMeta,
        type.isAcceptableOrUnknown(data['type']!, _typeMeta),
      );
    } else if (isInserting) {
      context.missing(_typeMeta);
    }
    if (data.containsKey('quantity')) {
      context.handle(
        _quantityMeta,
        quantity.isAcceptableOrUnknown(data['quantity']!, _quantityMeta),
      );
    } else if (isInserting) {
      context.missing(_quantityMeta);
    }
    if (data.containsKey('occurred_at')) {
      context.handle(
        _occurredAtMeta,
        occurredAt.isAcceptableOrUnknown(data['occurred_at']!, _occurredAtMeta),
      );
    } else if (isInserting) {
      context.missing(_occurredAtMeta);
    }
    if (data.containsKey('pending')) {
      context.handle(
        _pendingMeta,
        pending.isAcceptableOrUnknown(data['pending']!, _pendingMeta),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  StockMovement map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return StockMovement(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      workOrderId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}work_order_id'],
      )!,
      partId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}part_id'],
      )!,
      type: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}type'],
      )!,
      quantity: attachedDatabase.typeMapping.read(
        DriftSqlType.double,
        data['${effectivePrefix}quantity'],
      )!,
      occurredAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}occurred_at'],
      )!,
      pending: attachedDatabase.typeMapping.read(
        DriftSqlType.bool,
        data['${effectivePrefix}pending'],
      )!,
    );
  }

  @override
  $StockMovementsTable createAlias(String alias) {
    return $StockMovementsTable(attachedDatabase, alias);
  }
}

class StockMovement extends DataClass implements Insertable<StockMovement> {
  final String id;
  final String workOrderId;
  final String partId;

  /// ISSUE ou RETURN.
  final String type;
  final double quantity;
  final DateTime occurredAt;
  final bool pending;
  const StockMovement({
    required this.id,
    required this.workOrderId,
    required this.partId,
    required this.type,
    required this.quantity,
    required this.occurredAt,
    required this.pending,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['work_order_id'] = Variable<String>(workOrderId);
    map['part_id'] = Variable<String>(partId);
    map['type'] = Variable<String>(type);
    map['quantity'] = Variable<double>(quantity);
    map['occurred_at'] = Variable<DateTime>(occurredAt);
    map['pending'] = Variable<bool>(pending);
    return map;
  }

  StockMovementsCompanion toCompanion(bool nullToAbsent) {
    return StockMovementsCompanion(
      id: Value(id),
      workOrderId: Value(workOrderId),
      partId: Value(partId),
      type: Value(type),
      quantity: Value(quantity),
      occurredAt: Value(occurredAt),
      pending: Value(pending),
    );
  }

  factory StockMovement.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return StockMovement(
      id: serializer.fromJson<String>(json['id']),
      workOrderId: serializer.fromJson<String>(json['workOrderId']),
      partId: serializer.fromJson<String>(json['partId']),
      type: serializer.fromJson<String>(json['type']),
      quantity: serializer.fromJson<double>(json['quantity']),
      occurredAt: serializer.fromJson<DateTime>(json['occurredAt']),
      pending: serializer.fromJson<bool>(json['pending']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'workOrderId': serializer.toJson<String>(workOrderId),
      'partId': serializer.toJson<String>(partId),
      'type': serializer.toJson<String>(type),
      'quantity': serializer.toJson<double>(quantity),
      'occurredAt': serializer.toJson<DateTime>(occurredAt),
      'pending': serializer.toJson<bool>(pending),
    };
  }

  StockMovement copyWith({
    String? id,
    String? workOrderId,
    String? partId,
    String? type,
    double? quantity,
    DateTime? occurredAt,
    bool? pending,
  }) => StockMovement(
    id: id ?? this.id,
    workOrderId: workOrderId ?? this.workOrderId,
    partId: partId ?? this.partId,
    type: type ?? this.type,
    quantity: quantity ?? this.quantity,
    occurredAt: occurredAt ?? this.occurredAt,
    pending: pending ?? this.pending,
  );
  StockMovement copyWithCompanion(StockMovementsCompanion data) {
    return StockMovement(
      id: data.id.present ? data.id.value : this.id,
      workOrderId: data.workOrderId.present
          ? data.workOrderId.value
          : this.workOrderId,
      partId: data.partId.present ? data.partId.value : this.partId,
      type: data.type.present ? data.type.value : this.type,
      quantity: data.quantity.present ? data.quantity.value : this.quantity,
      occurredAt: data.occurredAt.present
          ? data.occurredAt.value
          : this.occurredAt,
      pending: data.pending.present ? data.pending.value : this.pending,
    );
  }

  @override
  String toString() {
    return (StringBuffer('StockMovement(')
          ..write('id: $id, ')
          ..write('workOrderId: $workOrderId, ')
          ..write('partId: $partId, ')
          ..write('type: $type, ')
          ..write('quantity: $quantity, ')
          ..write('occurredAt: $occurredAt, ')
          ..write('pending: $pending')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode =>
      Object.hash(id, workOrderId, partId, type, quantity, occurredAt, pending);
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is StockMovement &&
          other.id == this.id &&
          other.workOrderId == this.workOrderId &&
          other.partId == this.partId &&
          other.type == this.type &&
          other.quantity == this.quantity &&
          other.occurredAt == this.occurredAt &&
          other.pending == this.pending);
}

class StockMovementsCompanion extends UpdateCompanion<StockMovement> {
  final Value<String> id;
  final Value<String> workOrderId;
  final Value<String> partId;
  final Value<String> type;
  final Value<double> quantity;
  final Value<DateTime> occurredAt;
  final Value<bool> pending;
  final Value<int> rowid;
  const StockMovementsCompanion({
    this.id = const Value.absent(),
    this.workOrderId = const Value.absent(),
    this.partId = const Value.absent(),
    this.type = const Value.absent(),
    this.quantity = const Value.absent(),
    this.occurredAt = const Value.absent(),
    this.pending = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  StockMovementsCompanion.insert({
    required String id,
    required String workOrderId,
    required String partId,
    required String type,
    required double quantity,
    required DateTime occurredAt,
    this.pending = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       workOrderId = Value(workOrderId),
       partId = Value(partId),
       type = Value(type),
       quantity = Value(quantity),
       occurredAt = Value(occurredAt);
  static Insertable<StockMovement> custom({
    Expression<String>? id,
    Expression<String>? workOrderId,
    Expression<String>? partId,
    Expression<String>? type,
    Expression<double>? quantity,
    Expression<DateTime>? occurredAt,
    Expression<bool>? pending,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (workOrderId != null) 'work_order_id': workOrderId,
      if (partId != null) 'part_id': partId,
      if (type != null) 'type': type,
      if (quantity != null) 'quantity': quantity,
      if (occurredAt != null) 'occurred_at': occurredAt,
      if (pending != null) 'pending': pending,
      if (rowid != null) 'rowid': rowid,
    });
  }

  StockMovementsCompanion copyWith({
    Value<String>? id,
    Value<String>? workOrderId,
    Value<String>? partId,
    Value<String>? type,
    Value<double>? quantity,
    Value<DateTime>? occurredAt,
    Value<bool>? pending,
    Value<int>? rowid,
  }) {
    return StockMovementsCompanion(
      id: id ?? this.id,
      workOrderId: workOrderId ?? this.workOrderId,
      partId: partId ?? this.partId,
      type: type ?? this.type,
      quantity: quantity ?? this.quantity,
      occurredAt: occurredAt ?? this.occurredAt,
      pending: pending ?? this.pending,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (workOrderId.present) {
      map['work_order_id'] = Variable<String>(workOrderId.value);
    }
    if (partId.present) {
      map['part_id'] = Variable<String>(partId.value);
    }
    if (type.present) {
      map['type'] = Variable<String>(type.value);
    }
    if (quantity.present) {
      map['quantity'] = Variable<double>(quantity.value);
    }
    if (occurredAt.present) {
      map['occurred_at'] = Variable<DateTime>(occurredAt.value);
    }
    if (pending.present) {
      map['pending'] = Variable<bool>(pending.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('StockMovementsCompanion(')
          ..write('id: $id, ')
          ..write('workOrderId: $workOrderId, ')
          ..write('partId: $partId, ')
          ..write('type: $type, ')
          ..write('quantity: $quantity, ')
          ..write('occurredAt: $occurredAt, ')
          ..write('pending: $pending, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $WorkRequestsTable extends WorkRequests
    with TableInfo<$WorkRequestsTable, WorkRequest> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $WorkRequestsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _equipmentIdMeta = const VerificationMeta(
    'equipmentId',
  );
  @override
  late final GeneratedColumn<String> equipmentId = GeneratedColumn<String>(
    'equipment_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _descriptionMeta = const VerificationMeta(
    'description',
  );
  @override
  late final GeneratedColumn<String> description = GeneratedColumn<String>(
    'description',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _urgencyMeta = const VerificationMeta(
    'urgency',
  );
  @override
  late final GeneratedColumn<String> urgency = GeneratedColumn<String>(
    'urgency',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _equipmentStoppedMeta = const VerificationMeta(
    'equipmentStopped',
  );
  @override
  late final GeneratedColumn<bool> equipmentStopped = GeneratedColumn<bool>(
    'equipment_stopped',
    aliasedName,
    false,
    type: DriftSqlType.bool,
    requiredDuringInsert: true,
    defaultConstraints: GeneratedColumn.constraintIsAlways(
      'CHECK ("equipment_stopped" IN (0, 1))',
    ),
  );
  static const VerificationMeta _observedAtMeta = const VerificationMeta(
    'observedAt',
  );
  @override
  late final GeneratedColumn<DateTime> observedAt = GeneratedColumn<DateTime>(
    'observed_at',
    aliasedName,
    false,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _numberMeta = const VerificationMeta('number');
  @override
  late final GeneratedColumn<String> number = GeneratedColumn<String>(
    'number',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _pendingMeta = const VerificationMeta(
    'pending',
  );
  @override
  late final GeneratedColumn<bool> pending = GeneratedColumn<bool>(
    'pending',
    aliasedName,
    false,
    type: DriftSqlType.bool,
    requiredDuringInsert: false,
    defaultConstraints: GeneratedColumn.constraintIsAlways(
      'CHECK ("pending" IN (0, 1))',
    ),
    defaultValue: const Constant(true),
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    equipmentId,
    description,
    urgency,
    equipmentStopped,
    observedAt,
    number,
    pending,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'work_requests';
  @override
  VerificationContext validateIntegrity(
    Insertable<WorkRequest> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('equipment_id')) {
      context.handle(
        _equipmentIdMeta,
        equipmentId.isAcceptableOrUnknown(
          data['equipment_id']!,
          _equipmentIdMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_equipmentIdMeta);
    }
    if (data.containsKey('description')) {
      context.handle(
        _descriptionMeta,
        description.isAcceptableOrUnknown(
          data['description']!,
          _descriptionMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_descriptionMeta);
    }
    if (data.containsKey('urgency')) {
      context.handle(
        _urgencyMeta,
        urgency.isAcceptableOrUnknown(data['urgency']!, _urgencyMeta),
      );
    } else if (isInserting) {
      context.missing(_urgencyMeta);
    }
    if (data.containsKey('equipment_stopped')) {
      context.handle(
        _equipmentStoppedMeta,
        equipmentStopped.isAcceptableOrUnknown(
          data['equipment_stopped']!,
          _equipmentStoppedMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_equipmentStoppedMeta);
    }
    if (data.containsKey('observed_at')) {
      context.handle(
        _observedAtMeta,
        observedAt.isAcceptableOrUnknown(data['observed_at']!, _observedAtMeta),
      );
    } else if (isInserting) {
      context.missing(_observedAtMeta);
    }
    if (data.containsKey('number')) {
      context.handle(
        _numberMeta,
        number.isAcceptableOrUnknown(data['number']!, _numberMeta),
      );
    }
    if (data.containsKey('pending')) {
      context.handle(
        _pendingMeta,
        pending.isAcceptableOrUnknown(data['pending']!, _pendingMeta),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  WorkRequest map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return WorkRequest(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      equipmentId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}equipment_id'],
      )!,
      description: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}description'],
      )!,
      urgency: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}urgency'],
      )!,
      equipmentStopped: attachedDatabase.typeMapping.read(
        DriftSqlType.bool,
        data['${effectivePrefix}equipment_stopped'],
      )!,
      observedAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}observed_at'],
      )!,
      number: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}number'],
      ),
      pending: attachedDatabase.typeMapping.read(
        DriftSqlType.bool,
        data['${effectivePrefix}pending'],
      )!,
    );
  }

  @override
  $WorkRequestsTable createAlias(String alias) {
    return $WorkRequestsTable(attachedDatabase, alias);
  }
}

class WorkRequest extends DataClass implements Insertable<WorkRequest> {
  final String id;
  final String equipmentId;
  final String description;
  final String urgency;
  final bool equipmentStopped;
  final DateTime observedAt;
  final String? number;
  final bool pending;
  const WorkRequest({
    required this.id,
    required this.equipmentId,
    required this.description,
    required this.urgency,
    required this.equipmentStopped,
    required this.observedAt,
    this.number,
    required this.pending,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['equipment_id'] = Variable<String>(equipmentId);
    map['description'] = Variable<String>(description);
    map['urgency'] = Variable<String>(urgency);
    map['equipment_stopped'] = Variable<bool>(equipmentStopped);
    map['observed_at'] = Variable<DateTime>(observedAt);
    if (!nullToAbsent || number != null) {
      map['number'] = Variable<String>(number);
    }
    map['pending'] = Variable<bool>(pending);
    return map;
  }

  WorkRequestsCompanion toCompanion(bool nullToAbsent) {
    return WorkRequestsCompanion(
      id: Value(id),
      equipmentId: Value(equipmentId),
      description: Value(description),
      urgency: Value(urgency),
      equipmentStopped: Value(equipmentStopped),
      observedAt: Value(observedAt),
      number: number == null && nullToAbsent
          ? const Value.absent()
          : Value(number),
      pending: Value(pending),
    );
  }

  factory WorkRequest.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return WorkRequest(
      id: serializer.fromJson<String>(json['id']),
      equipmentId: serializer.fromJson<String>(json['equipmentId']),
      description: serializer.fromJson<String>(json['description']),
      urgency: serializer.fromJson<String>(json['urgency']),
      equipmentStopped: serializer.fromJson<bool>(json['equipmentStopped']),
      observedAt: serializer.fromJson<DateTime>(json['observedAt']),
      number: serializer.fromJson<String?>(json['number']),
      pending: serializer.fromJson<bool>(json['pending']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'equipmentId': serializer.toJson<String>(equipmentId),
      'description': serializer.toJson<String>(description),
      'urgency': serializer.toJson<String>(urgency),
      'equipmentStopped': serializer.toJson<bool>(equipmentStopped),
      'observedAt': serializer.toJson<DateTime>(observedAt),
      'number': serializer.toJson<String?>(number),
      'pending': serializer.toJson<bool>(pending),
    };
  }

  WorkRequest copyWith({
    String? id,
    String? equipmentId,
    String? description,
    String? urgency,
    bool? equipmentStopped,
    DateTime? observedAt,
    Value<String?> number = const Value.absent(),
    bool? pending,
  }) => WorkRequest(
    id: id ?? this.id,
    equipmentId: equipmentId ?? this.equipmentId,
    description: description ?? this.description,
    urgency: urgency ?? this.urgency,
    equipmentStopped: equipmentStopped ?? this.equipmentStopped,
    observedAt: observedAt ?? this.observedAt,
    number: number.present ? number.value : this.number,
    pending: pending ?? this.pending,
  );
  WorkRequest copyWithCompanion(WorkRequestsCompanion data) {
    return WorkRequest(
      id: data.id.present ? data.id.value : this.id,
      equipmentId: data.equipmentId.present
          ? data.equipmentId.value
          : this.equipmentId,
      description: data.description.present
          ? data.description.value
          : this.description,
      urgency: data.urgency.present ? data.urgency.value : this.urgency,
      equipmentStopped: data.equipmentStopped.present
          ? data.equipmentStopped.value
          : this.equipmentStopped,
      observedAt: data.observedAt.present
          ? data.observedAt.value
          : this.observedAt,
      number: data.number.present ? data.number.value : this.number,
      pending: data.pending.present ? data.pending.value : this.pending,
    );
  }

  @override
  String toString() {
    return (StringBuffer('WorkRequest(')
          ..write('id: $id, ')
          ..write('equipmentId: $equipmentId, ')
          ..write('description: $description, ')
          ..write('urgency: $urgency, ')
          ..write('equipmentStopped: $equipmentStopped, ')
          ..write('observedAt: $observedAt, ')
          ..write('number: $number, ')
          ..write('pending: $pending')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
    id,
    equipmentId,
    description,
    urgency,
    equipmentStopped,
    observedAt,
    number,
    pending,
  );
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is WorkRequest &&
          other.id == this.id &&
          other.equipmentId == this.equipmentId &&
          other.description == this.description &&
          other.urgency == this.urgency &&
          other.equipmentStopped == this.equipmentStopped &&
          other.observedAt == this.observedAt &&
          other.number == this.number &&
          other.pending == this.pending);
}

class WorkRequestsCompanion extends UpdateCompanion<WorkRequest> {
  final Value<String> id;
  final Value<String> equipmentId;
  final Value<String> description;
  final Value<String> urgency;
  final Value<bool> equipmentStopped;
  final Value<DateTime> observedAt;
  final Value<String?> number;
  final Value<bool> pending;
  final Value<int> rowid;
  const WorkRequestsCompanion({
    this.id = const Value.absent(),
    this.equipmentId = const Value.absent(),
    this.description = const Value.absent(),
    this.urgency = const Value.absent(),
    this.equipmentStopped = const Value.absent(),
    this.observedAt = const Value.absent(),
    this.number = const Value.absent(),
    this.pending = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  WorkRequestsCompanion.insert({
    required String id,
    required String equipmentId,
    required String description,
    required String urgency,
    required bool equipmentStopped,
    required DateTime observedAt,
    this.number = const Value.absent(),
    this.pending = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       equipmentId = Value(equipmentId),
       description = Value(description),
       urgency = Value(urgency),
       equipmentStopped = Value(equipmentStopped),
       observedAt = Value(observedAt);
  static Insertable<WorkRequest> custom({
    Expression<String>? id,
    Expression<String>? equipmentId,
    Expression<String>? description,
    Expression<String>? urgency,
    Expression<bool>? equipmentStopped,
    Expression<DateTime>? observedAt,
    Expression<String>? number,
    Expression<bool>? pending,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (equipmentId != null) 'equipment_id': equipmentId,
      if (description != null) 'description': description,
      if (urgency != null) 'urgency': urgency,
      if (equipmentStopped != null) 'equipment_stopped': equipmentStopped,
      if (observedAt != null) 'observed_at': observedAt,
      if (number != null) 'number': number,
      if (pending != null) 'pending': pending,
      if (rowid != null) 'rowid': rowid,
    });
  }

  WorkRequestsCompanion copyWith({
    Value<String>? id,
    Value<String>? equipmentId,
    Value<String>? description,
    Value<String>? urgency,
    Value<bool>? equipmentStopped,
    Value<DateTime>? observedAt,
    Value<String?>? number,
    Value<bool>? pending,
    Value<int>? rowid,
  }) {
    return WorkRequestsCompanion(
      id: id ?? this.id,
      equipmentId: equipmentId ?? this.equipmentId,
      description: description ?? this.description,
      urgency: urgency ?? this.urgency,
      equipmentStopped: equipmentStopped ?? this.equipmentStopped,
      observedAt: observedAt ?? this.observedAt,
      number: number ?? this.number,
      pending: pending ?? this.pending,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (equipmentId.present) {
      map['equipment_id'] = Variable<String>(equipmentId.value);
    }
    if (description.present) {
      map['description'] = Variable<String>(description.value);
    }
    if (urgency.present) {
      map['urgency'] = Variable<String>(urgency.value);
    }
    if (equipmentStopped.present) {
      map['equipment_stopped'] = Variable<bool>(equipmentStopped.value);
    }
    if (observedAt.present) {
      map['observed_at'] = Variable<DateTime>(observedAt.value);
    }
    if (number.present) {
      map['number'] = Variable<String>(number.value);
    }
    if (pending.present) {
      map['pending'] = Variable<bool>(pending.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('WorkRequestsCompanion(')
          ..write('id: $id, ')
          ..write('equipmentId: $equipmentId, ')
          ..write('description: $description, ')
          ..write('urgency: $urgency, ')
          ..write('equipmentStopped: $equipmentStopped, ')
          ..write('observedAt: $observedAt, ')
          ..write('number: $number, ')
          ..write('pending: $pending, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $PendingOperationsTable extends PendingOperations
    with TableInfo<$PendingOperationsTable, PendingOperation> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $PendingOperationsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _seqMeta = const VerificationMeta('seq');
  @override
  late final GeneratedColumn<int> seq = GeneratedColumn<int>(
    'seq',
    aliasedName,
    false,
    hasAutoIncrement: true,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
    defaultConstraints: GeneratedColumn.constraintIsAlways(
      'PRIMARY KEY AUTOINCREMENT',
    ),
  );
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
    defaultConstraints: GeneratedColumn.constraintIsAlways('UNIQUE'),
  );
  static const VerificationMeta _typeMeta = const VerificationMeta('type');
  @override
  late final GeneratedColumn<String> type = GeneratedColumn<String>(
    'type',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _entityTypeMeta = const VerificationMeta(
    'entityType',
  );
  @override
  late final GeneratedColumn<String> entityType = GeneratedColumn<String>(
    'entity_type',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _entityIdMeta = const VerificationMeta(
    'entityId',
  );
  @override
  late final GeneratedColumn<String> entityId = GeneratedColumn<String>(
    'entity_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _groupIdMeta = const VerificationMeta(
    'groupId',
  );
  @override
  late final GeneratedColumn<String> groupId = GeneratedColumn<String>(
    'group_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _sendGroupMeta = const VerificationMeta(
    'sendGroup',
  );
  @override
  late final GeneratedColumn<String> sendGroup = GeneratedColumn<String>(
    'send_group',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _baseVersionMeta = const VerificationMeta(
    'baseVersion',
  );
  @override
  late final GeneratedColumn<int> baseVersion = GeneratedColumn<int>(
    'base_version',
    aliasedName,
    true,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _payloadMeta = const VerificationMeta(
    'payload',
  );
  @override
  late final GeneratedColumn<String> payload = GeneratedColumn<String>(
    'payload',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _createdAtMeta = const VerificationMeta(
    'createdAt',
  );
  @override
  late final GeneratedColumn<DateTime> createdAt = GeneratedColumn<DateTime>(
    'created_at',
    aliasedName,
    false,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _attemptsMeta = const VerificationMeta(
    'attempts',
  );
  @override
  late final GeneratedColumn<int> attempts = GeneratedColumn<int>(
    'attempts',
    aliasedName,
    false,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
    defaultValue: const Constant(0),
  );
  static const VerificationMeta _lastErrorMeta = const VerificationMeta(
    'lastError',
  );
  @override
  late final GeneratedColumn<String> lastError = GeneratedColumn<String>(
    'last_error',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _lastErrorCodeMeta = const VerificationMeta(
    'lastErrorCode',
  );
  @override
  late final GeneratedColumn<String> lastErrorCode = GeneratedColumn<String>(
    'last_error_code',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _stateMeta = const VerificationMeta('state');
  @override
  late final GeneratedColumn<String> state = GeneratedColumn<String>(
    'state',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
    defaultValue: const Constant('PENDING'),
  );
  @override
  List<GeneratedColumn> get $columns => [
    seq,
    id,
    type,
    entityType,
    entityId,
    groupId,
    sendGroup,
    baseVersion,
    payload,
    createdAt,
    attempts,
    lastError,
    lastErrorCode,
    state,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'pending_operations';
  @override
  VerificationContext validateIntegrity(
    Insertable<PendingOperation> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('seq')) {
      context.handle(
        _seqMeta,
        seq.isAcceptableOrUnknown(data['seq']!, _seqMeta),
      );
    }
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('type')) {
      context.handle(
        _typeMeta,
        type.isAcceptableOrUnknown(data['type']!, _typeMeta),
      );
    } else if (isInserting) {
      context.missing(_typeMeta);
    }
    if (data.containsKey('entity_type')) {
      context.handle(
        _entityTypeMeta,
        entityType.isAcceptableOrUnknown(data['entity_type']!, _entityTypeMeta),
      );
    } else if (isInserting) {
      context.missing(_entityTypeMeta);
    }
    if (data.containsKey('entity_id')) {
      context.handle(
        _entityIdMeta,
        entityId.isAcceptableOrUnknown(data['entity_id']!, _entityIdMeta),
      );
    } else if (isInserting) {
      context.missing(_entityIdMeta);
    }
    if (data.containsKey('group_id')) {
      context.handle(
        _groupIdMeta,
        groupId.isAcceptableOrUnknown(data['group_id']!, _groupIdMeta),
      );
    } else if (isInserting) {
      context.missing(_groupIdMeta);
    }
    if (data.containsKey('send_group')) {
      context.handle(
        _sendGroupMeta,
        sendGroup.isAcceptableOrUnknown(data['send_group']!, _sendGroupMeta),
      );
    }
    if (data.containsKey('base_version')) {
      context.handle(
        _baseVersionMeta,
        baseVersion.isAcceptableOrUnknown(
          data['base_version']!,
          _baseVersionMeta,
        ),
      );
    }
    if (data.containsKey('payload')) {
      context.handle(
        _payloadMeta,
        payload.isAcceptableOrUnknown(data['payload']!, _payloadMeta),
      );
    } else if (isInserting) {
      context.missing(_payloadMeta);
    }
    if (data.containsKey('created_at')) {
      context.handle(
        _createdAtMeta,
        createdAt.isAcceptableOrUnknown(data['created_at']!, _createdAtMeta),
      );
    } else if (isInserting) {
      context.missing(_createdAtMeta);
    }
    if (data.containsKey('attempts')) {
      context.handle(
        _attemptsMeta,
        attempts.isAcceptableOrUnknown(data['attempts']!, _attemptsMeta),
      );
    }
    if (data.containsKey('last_error')) {
      context.handle(
        _lastErrorMeta,
        lastError.isAcceptableOrUnknown(data['last_error']!, _lastErrorMeta),
      );
    }
    if (data.containsKey('last_error_code')) {
      context.handle(
        _lastErrorCodeMeta,
        lastErrorCode.isAcceptableOrUnknown(
          data['last_error_code']!,
          _lastErrorCodeMeta,
        ),
      );
    }
    if (data.containsKey('state')) {
      context.handle(
        _stateMeta,
        state.isAcceptableOrUnknown(data['state']!, _stateMeta),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {seq};
  @override
  PendingOperation map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return PendingOperation(
      seq: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}seq'],
      )!,
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      type: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}type'],
      )!,
      entityType: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}entity_type'],
      )!,
      entityId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}entity_id'],
      )!,
      groupId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}group_id'],
      )!,
      sendGroup: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}send_group'],
      ),
      baseVersion: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}base_version'],
      ),
      payload: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}payload'],
      )!,
      createdAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}created_at'],
      )!,
      attempts: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}attempts'],
      )!,
      lastError: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}last_error'],
      ),
      lastErrorCode: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}last_error_code'],
      ),
      state: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}state'],
      )!,
    );
  }

  @override
  $PendingOperationsTable createAlias(String alias) {
    return $PendingOperationsTable(attachedDatabase, alias);
  }
}

class PendingOperation extends DataClass
    implements Insertable<PendingOperation> {
  /// Ordre local strict.
  final int seq;

  /// UUID v7 de l'opération.
  final String id;
  final String type;
  final String entityType;
  final String entityId;

  /// Groupe de blocage : `work-order:<id>`, `part:<id>`, `meter:<id>`… Une opération refusée bloque les
  /// suivantes de son groupe, pas les autres.
  final String groupId;

  /// Groupe d'envoi (phase 7, ADR 0015) : ses opérations partent dans l'ordre de [seq], une à la fois ; des
  /// groupes différents partent en parallèle. Toutes les opérations d'un OT (pièces comprises) partagent
  /// `work-order:<id>`. Null = [groupId] (opérations antérieures à la phase 7).
  final String? sendGroup;
  final int? baseVersion;
  final String payload;
  final DateTime createdAt;
  final int attempts;
  final String? lastError;
  final String? lastErrorCode;

  /// PENDING ou FAILED.
  final String state;
  const PendingOperation({
    required this.seq,
    required this.id,
    required this.type,
    required this.entityType,
    required this.entityId,
    required this.groupId,
    this.sendGroup,
    this.baseVersion,
    required this.payload,
    required this.createdAt,
    required this.attempts,
    this.lastError,
    this.lastErrorCode,
    required this.state,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['seq'] = Variable<int>(seq);
    map['id'] = Variable<String>(id);
    map['type'] = Variable<String>(type);
    map['entity_type'] = Variable<String>(entityType);
    map['entity_id'] = Variable<String>(entityId);
    map['group_id'] = Variable<String>(groupId);
    if (!nullToAbsent || sendGroup != null) {
      map['send_group'] = Variable<String>(sendGroup);
    }
    if (!nullToAbsent || baseVersion != null) {
      map['base_version'] = Variable<int>(baseVersion);
    }
    map['payload'] = Variable<String>(payload);
    map['created_at'] = Variable<DateTime>(createdAt);
    map['attempts'] = Variable<int>(attempts);
    if (!nullToAbsent || lastError != null) {
      map['last_error'] = Variable<String>(lastError);
    }
    if (!nullToAbsent || lastErrorCode != null) {
      map['last_error_code'] = Variable<String>(lastErrorCode);
    }
    map['state'] = Variable<String>(state);
    return map;
  }

  PendingOperationsCompanion toCompanion(bool nullToAbsent) {
    return PendingOperationsCompanion(
      seq: Value(seq),
      id: Value(id),
      type: Value(type),
      entityType: Value(entityType),
      entityId: Value(entityId),
      groupId: Value(groupId),
      sendGroup: sendGroup == null && nullToAbsent
          ? const Value.absent()
          : Value(sendGroup),
      baseVersion: baseVersion == null && nullToAbsent
          ? const Value.absent()
          : Value(baseVersion),
      payload: Value(payload),
      createdAt: Value(createdAt),
      attempts: Value(attempts),
      lastError: lastError == null && nullToAbsent
          ? const Value.absent()
          : Value(lastError),
      lastErrorCode: lastErrorCode == null && nullToAbsent
          ? const Value.absent()
          : Value(lastErrorCode),
      state: Value(state),
    );
  }

  factory PendingOperation.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return PendingOperation(
      seq: serializer.fromJson<int>(json['seq']),
      id: serializer.fromJson<String>(json['id']),
      type: serializer.fromJson<String>(json['type']),
      entityType: serializer.fromJson<String>(json['entityType']),
      entityId: serializer.fromJson<String>(json['entityId']),
      groupId: serializer.fromJson<String>(json['groupId']),
      sendGroup: serializer.fromJson<String?>(json['sendGroup']),
      baseVersion: serializer.fromJson<int?>(json['baseVersion']),
      payload: serializer.fromJson<String>(json['payload']),
      createdAt: serializer.fromJson<DateTime>(json['createdAt']),
      attempts: serializer.fromJson<int>(json['attempts']),
      lastError: serializer.fromJson<String?>(json['lastError']),
      lastErrorCode: serializer.fromJson<String?>(json['lastErrorCode']),
      state: serializer.fromJson<String>(json['state']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'seq': serializer.toJson<int>(seq),
      'id': serializer.toJson<String>(id),
      'type': serializer.toJson<String>(type),
      'entityType': serializer.toJson<String>(entityType),
      'entityId': serializer.toJson<String>(entityId),
      'groupId': serializer.toJson<String>(groupId),
      'sendGroup': serializer.toJson<String?>(sendGroup),
      'baseVersion': serializer.toJson<int?>(baseVersion),
      'payload': serializer.toJson<String>(payload),
      'createdAt': serializer.toJson<DateTime>(createdAt),
      'attempts': serializer.toJson<int>(attempts),
      'lastError': serializer.toJson<String?>(lastError),
      'lastErrorCode': serializer.toJson<String?>(lastErrorCode),
      'state': serializer.toJson<String>(state),
    };
  }

  PendingOperation copyWith({
    int? seq,
    String? id,
    String? type,
    String? entityType,
    String? entityId,
    String? groupId,
    Value<String?> sendGroup = const Value.absent(),
    Value<int?> baseVersion = const Value.absent(),
    String? payload,
    DateTime? createdAt,
    int? attempts,
    Value<String?> lastError = const Value.absent(),
    Value<String?> lastErrorCode = const Value.absent(),
    String? state,
  }) => PendingOperation(
    seq: seq ?? this.seq,
    id: id ?? this.id,
    type: type ?? this.type,
    entityType: entityType ?? this.entityType,
    entityId: entityId ?? this.entityId,
    groupId: groupId ?? this.groupId,
    sendGroup: sendGroup.present ? sendGroup.value : this.sendGroup,
    baseVersion: baseVersion.present ? baseVersion.value : this.baseVersion,
    payload: payload ?? this.payload,
    createdAt: createdAt ?? this.createdAt,
    attempts: attempts ?? this.attempts,
    lastError: lastError.present ? lastError.value : this.lastError,
    lastErrorCode: lastErrorCode.present
        ? lastErrorCode.value
        : this.lastErrorCode,
    state: state ?? this.state,
  );
  PendingOperation copyWithCompanion(PendingOperationsCompanion data) {
    return PendingOperation(
      seq: data.seq.present ? data.seq.value : this.seq,
      id: data.id.present ? data.id.value : this.id,
      type: data.type.present ? data.type.value : this.type,
      entityType: data.entityType.present
          ? data.entityType.value
          : this.entityType,
      entityId: data.entityId.present ? data.entityId.value : this.entityId,
      groupId: data.groupId.present ? data.groupId.value : this.groupId,
      sendGroup: data.sendGroup.present ? data.sendGroup.value : this.sendGroup,
      baseVersion: data.baseVersion.present
          ? data.baseVersion.value
          : this.baseVersion,
      payload: data.payload.present ? data.payload.value : this.payload,
      createdAt: data.createdAt.present ? data.createdAt.value : this.createdAt,
      attempts: data.attempts.present ? data.attempts.value : this.attempts,
      lastError: data.lastError.present ? data.lastError.value : this.lastError,
      lastErrorCode: data.lastErrorCode.present
          ? data.lastErrorCode.value
          : this.lastErrorCode,
      state: data.state.present ? data.state.value : this.state,
    );
  }

  @override
  String toString() {
    return (StringBuffer('PendingOperation(')
          ..write('seq: $seq, ')
          ..write('id: $id, ')
          ..write('type: $type, ')
          ..write('entityType: $entityType, ')
          ..write('entityId: $entityId, ')
          ..write('groupId: $groupId, ')
          ..write('sendGroup: $sendGroup, ')
          ..write('baseVersion: $baseVersion, ')
          ..write('payload: $payload, ')
          ..write('createdAt: $createdAt, ')
          ..write('attempts: $attempts, ')
          ..write('lastError: $lastError, ')
          ..write('lastErrorCode: $lastErrorCode, ')
          ..write('state: $state')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
    seq,
    id,
    type,
    entityType,
    entityId,
    groupId,
    sendGroup,
    baseVersion,
    payload,
    createdAt,
    attempts,
    lastError,
    lastErrorCode,
    state,
  );
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is PendingOperation &&
          other.seq == this.seq &&
          other.id == this.id &&
          other.type == this.type &&
          other.entityType == this.entityType &&
          other.entityId == this.entityId &&
          other.groupId == this.groupId &&
          other.sendGroup == this.sendGroup &&
          other.baseVersion == this.baseVersion &&
          other.payload == this.payload &&
          other.createdAt == this.createdAt &&
          other.attempts == this.attempts &&
          other.lastError == this.lastError &&
          other.lastErrorCode == this.lastErrorCode &&
          other.state == this.state);
}

class PendingOperationsCompanion extends UpdateCompanion<PendingOperation> {
  final Value<int> seq;
  final Value<String> id;
  final Value<String> type;
  final Value<String> entityType;
  final Value<String> entityId;
  final Value<String> groupId;
  final Value<String?> sendGroup;
  final Value<int?> baseVersion;
  final Value<String> payload;
  final Value<DateTime> createdAt;
  final Value<int> attempts;
  final Value<String?> lastError;
  final Value<String?> lastErrorCode;
  final Value<String> state;
  const PendingOperationsCompanion({
    this.seq = const Value.absent(),
    this.id = const Value.absent(),
    this.type = const Value.absent(),
    this.entityType = const Value.absent(),
    this.entityId = const Value.absent(),
    this.groupId = const Value.absent(),
    this.sendGroup = const Value.absent(),
    this.baseVersion = const Value.absent(),
    this.payload = const Value.absent(),
    this.createdAt = const Value.absent(),
    this.attempts = const Value.absent(),
    this.lastError = const Value.absent(),
    this.lastErrorCode = const Value.absent(),
    this.state = const Value.absent(),
  });
  PendingOperationsCompanion.insert({
    this.seq = const Value.absent(),
    required String id,
    required String type,
    required String entityType,
    required String entityId,
    required String groupId,
    this.sendGroup = const Value.absent(),
    this.baseVersion = const Value.absent(),
    required String payload,
    required DateTime createdAt,
    this.attempts = const Value.absent(),
    this.lastError = const Value.absent(),
    this.lastErrorCode = const Value.absent(),
    this.state = const Value.absent(),
  }) : id = Value(id),
       type = Value(type),
       entityType = Value(entityType),
       entityId = Value(entityId),
       groupId = Value(groupId),
       payload = Value(payload),
       createdAt = Value(createdAt);
  static Insertable<PendingOperation> custom({
    Expression<int>? seq,
    Expression<String>? id,
    Expression<String>? type,
    Expression<String>? entityType,
    Expression<String>? entityId,
    Expression<String>? groupId,
    Expression<String>? sendGroup,
    Expression<int>? baseVersion,
    Expression<String>? payload,
    Expression<DateTime>? createdAt,
    Expression<int>? attempts,
    Expression<String>? lastError,
    Expression<String>? lastErrorCode,
    Expression<String>? state,
  }) {
    return RawValuesInsertable({
      if (seq != null) 'seq': seq,
      if (id != null) 'id': id,
      if (type != null) 'type': type,
      if (entityType != null) 'entity_type': entityType,
      if (entityId != null) 'entity_id': entityId,
      if (groupId != null) 'group_id': groupId,
      if (sendGroup != null) 'send_group': sendGroup,
      if (baseVersion != null) 'base_version': baseVersion,
      if (payload != null) 'payload': payload,
      if (createdAt != null) 'created_at': createdAt,
      if (attempts != null) 'attempts': attempts,
      if (lastError != null) 'last_error': lastError,
      if (lastErrorCode != null) 'last_error_code': lastErrorCode,
      if (state != null) 'state': state,
    });
  }

  PendingOperationsCompanion copyWith({
    Value<int>? seq,
    Value<String>? id,
    Value<String>? type,
    Value<String>? entityType,
    Value<String>? entityId,
    Value<String>? groupId,
    Value<String?>? sendGroup,
    Value<int?>? baseVersion,
    Value<String>? payload,
    Value<DateTime>? createdAt,
    Value<int>? attempts,
    Value<String?>? lastError,
    Value<String?>? lastErrorCode,
    Value<String>? state,
  }) {
    return PendingOperationsCompanion(
      seq: seq ?? this.seq,
      id: id ?? this.id,
      type: type ?? this.type,
      entityType: entityType ?? this.entityType,
      entityId: entityId ?? this.entityId,
      groupId: groupId ?? this.groupId,
      sendGroup: sendGroup ?? this.sendGroup,
      baseVersion: baseVersion ?? this.baseVersion,
      payload: payload ?? this.payload,
      createdAt: createdAt ?? this.createdAt,
      attempts: attempts ?? this.attempts,
      lastError: lastError ?? this.lastError,
      lastErrorCode: lastErrorCode ?? this.lastErrorCode,
      state: state ?? this.state,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (seq.present) {
      map['seq'] = Variable<int>(seq.value);
    }
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (type.present) {
      map['type'] = Variable<String>(type.value);
    }
    if (entityType.present) {
      map['entity_type'] = Variable<String>(entityType.value);
    }
    if (entityId.present) {
      map['entity_id'] = Variable<String>(entityId.value);
    }
    if (groupId.present) {
      map['group_id'] = Variable<String>(groupId.value);
    }
    if (sendGroup.present) {
      map['send_group'] = Variable<String>(sendGroup.value);
    }
    if (baseVersion.present) {
      map['base_version'] = Variable<int>(baseVersion.value);
    }
    if (payload.present) {
      map['payload'] = Variable<String>(payload.value);
    }
    if (createdAt.present) {
      map['created_at'] = Variable<DateTime>(createdAt.value);
    }
    if (attempts.present) {
      map['attempts'] = Variable<int>(attempts.value);
    }
    if (lastError.present) {
      map['last_error'] = Variable<String>(lastError.value);
    }
    if (lastErrorCode.present) {
      map['last_error_code'] = Variable<String>(lastErrorCode.value);
    }
    if (state.present) {
      map['state'] = Variable<String>(state.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('PendingOperationsCompanion(')
          ..write('seq: $seq, ')
          ..write('id: $id, ')
          ..write('type: $type, ')
          ..write('entityType: $entityType, ')
          ..write('entityId: $entityId, ')
          ..write('groupId: $groupId, ')
          ..write('sendGroup: $sendGroup, ')
          ..write('baseVersion: $baseVersion, ')
          ..write('payload: $payload, ')
          ..write('createdAt: $createdAt, ')
          ..write('attempts: $attempts, ')
          ..write('lastError: $lastError, ')
          ..write('lastErrorCode: $lastErrorCode, ')
          ..write('state: $state')
          ..write(')'))
        .toString();
  }
}

class $SyncConflictsTable extends SyncConflicts
    with TableInfo<$SyncConflictsTable, SyncConflictEntry> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $SyncConflictsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _workOrderIdMeta = const VerificationMeta(
    'workOrderId',
  );
  @override
  late final GeneratedColumn<String> workOrderId = GeneratedColumn<String>(
    'work_order_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _taskIdMeta = const VerificationMeta('taskId');
  @override
  late final GeneratedColumn<String> taskId = GeneratedColumn<String>(
    'task_id',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _kindMeta = const VerificationMeta('kind');
  @override
  late final GeneratedColumn<String> kind = GeneratedColumn<String>(
    'kind',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _fieldMeta = const VerificationMeta('field');
  @override
  late final GeneratedColumn<String> field = GeneratedColumn<String>(
    'field',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _statusMeta = const VerificationMeta('status');
  @override
  late final GeneratedColumn<String> status = GeneratedColumn<String>(
    'status',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
    defaultValue: const Constant('OPEN'),
  );
  static const VerificationMeta _resolutionMeta = const VerificationMeta(
    'resolution',
  );
  @override
  late final GeneratedColumn<String> resolution = GeneratedColumn<String>(
    'resolution',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _seenAtMeta = const VerificationMeta('seenAt');
  @override
  late final GeneratedColumn<DateTime> seenAt = GeneratedColumn<DateTime>(
    'seen_at',
    aliasedName,
    false,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: true,
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    workOrderId,
    taskId,
    kind,
    field,
    status,
    resolution,
    seenAt,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'sync_conflicts';
  @override
  VerificationContext validateIntegrity(
    Insertable<SyncConflictEntry> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('work_order_id')) {
      context.handle(
        _workOrderIdMeta,
        workOrderId.isAcceptableOrUnknown(
          data['work_order_id']!,
          _workOrderIdMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_workOrderIdMeta);
    }
    if (data.containsKey('task_id')) {
      context.handle(
        _taskIdMeta,
        taskId.isAcceptableOrUnknown(data['task_id']!, _taskIdMeta),
      );
    }
    if (data.containsKey('kind')) {
      context.handle(
        _kindMeta,
        kind.isAcceptableOrUnknown(data['kind']!, _kindMeta),
      );
    }
    if (data.containsKey('field')) {
      context.handle(
        _fieldMeta,
        field.isAcceptableOrUnknown(data['field']!, _fieldMeta),
      );
    }
    if (data.containsKey('status')) {
      context.handle(
        _statusMeta,
        status.isAcceptableOrUnknown(data['status']!, _statusMeta),
      );
    }
    if (data.containsKey('resolution')) {
      context.handle(
        _resolutionMeta,
        resolution.isAcceptableOrUnknown(data['resolution']!, _resolutionMeta),
      );
    }
    if (data.containsKey('seen_at')) {
      context.handle(
        _seenAtMeta,
        seenAt.isAcceptableOrUnknown(data['seen_at']!, _seenAtMeta),
      );
    } else if (isInserting) {
      context.missing(_seenAtMeta);
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  SyncConflictEntry map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return SyncConflictEntry(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      workOrderId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}work_order_id'],
      )!,
      taskId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}task_id'],
      ),
      kind: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}kind'],
      ),
      field: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}field'],
      ),
      status: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}status'],
      )!,
      resolution: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}resolution'],
      ),
      seenAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}seen_at'],
      )!,
    );
  }

  @override
  $SyncConflictsTable createAlias(String alias) {
    return $SyncConflictsTable(attachedDatabase, alias);
  }
}

class SyncConflictEntry extends DataClass
    implements Insertable<SyncConflictEntry> {
  final String id;
  final String workOrderId;
  final String? taskId;

  /// FIELD, LATE_UPDATE, STATUS_ROLLBACK, CANCELLED_WORK, LATE_ADDITION ; null tant que seul l'en-tête
  /// `X-Sync-Conflict` est connu.
  final String? kind;
  final String? field;
  final String status;

  /// KEEP_SERVER ou TAKE_MOBILE.
  final String? resolution;
  final DateTime seenAt;
  const SyncConflictEntry({
    required this.id,
    required this.workOrderId,
    this.taskId,
    this.kind,
    this.field,
    required this.status,
    this.resolution,
    required this.seenAt,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['work_order_id'] = Variable<String>(workOrderId);
    if (!nullToAbsent || taskId != null) {
      map['task_id'] = Variable<String>(taskId);
    }
    if (!nullToAbsent || kind != null) {
      map['kind'] = Variable<String>(kind);
    }
    if (!nullToAbsent || field != null) {
      map['field'] = Variable<String>(field);
    }
    map['status'] = Variable<String>(status);
    if (!nullToAbsent || resolution != null) {
      map['resolution'] = Variable<String>(resolution);
    }
    map['seen_at'] = Variable<DateTime>(seenAt);
    return map;
  }

  SyncConflictsCompanion toCompanion(bool nullToAbsent) {
    return SyncConflictsCompanion(
      id: Value(id),
      workOrderId: Value(workOrderId),
      taskId: taskId == null && nullToAbsent
          ? const Value.absent()
          : Value(taskId),
      kind: kind == null && nullToAbsent ? const Value.absent() : Value(kind),
      field: field == null && nullToAbsent
          ? const Value.absent()
          : Value(field),
      status: Value(status),
      resolution: resolution == null && nullToAbsent
          ? const Value.absent()
          : Value(resolution),
      seenAt: Value(seenAt),
    );
  }

  factory SyncConflictEntry.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return SyncConflictEntry(
      id: serializer.fromJson<String>(json['id']),
      workOrderId: serializer.fromJson<String>(json['workOrderId']),
      taskId: serializer.fromJson<String?>(json['taskId']),
      kind: serializer.fromJson<String?>(json['kind']),
      field: serializer.fromJson<String?>(json['field']),
      status: serializer.fromJson<String>(json['status']),
      resolution: serializer.fromJson<String?>(json['resolution']),
      seenAt: serializer.fromJson<DateTime>(json['seenAt']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'workOrderId': serializer.toJson<String>(workOrderId),
      'taskId': serializer.toJson<String?>(taskId),
      'kind': serializer.toJson<String?>(kind),
      'field': serializer.toJson<String?>(field),
      'status': serializer.toJson<String>(status),
      'resolution': serializer.toJson<String?>(resolution),
      'seenAt': serializer.toJson<DateTime>(seenAt),
    };
  }

  SyncConflictEntry copyWith({
    String? id,
    String? workOrderId,
    Value<String?> taskId = const Value.absent(),
    Value<String?> kind = const Value.absent(),
    Value<String?> field = const Value.absent(),
    String? status,
    Value<String?> resolution = const Value.absent(),
    DateTime? seenAt,
  }) => SyncConflictEntry(
    id: id ?? this.id,
    workOrderId: workOrderId ?? this.workOrderId,
    taskId: taskId.present ? taskId.value : this.taskId,
    kind: kind.present ? kind.value : this.kind,
    field: field.present ? field.value : this.field,
    status: status ?? this.status,
    resolution: resolution.present ? resolution.value : this.resolution,
    seenAt: seenAt ?? this.seenAt,
  );
  SyncConflictEntry copyWithCompanion(SyncConflictsCompanion data) {
    return SyncConflictEntry(
      id: data.id.present ? data.id.value : this.id,
      workOrderId: data.workOrderId.present
          ? data.workOrderId.value
          : this.workOrderId,
      taskId: data.taskId.present ? data.taskId.value : this.taskId,
      kind: data.kind.present ? data.kind.value : this.kind,
      field: data.field.present ? data.field.value : this.field,
      status: data.status.present ? data.status.value : this.status,
      resolution: data.resolution.present
          ? data.resolution.value
          : this.resolution,
      seenAt: data.seenAt.present ? data.seenAt.value : this.seenAt,
    );
  }

  @override
  String toString() {
    return (StringBuffer('SyncConflictEntry(')
          ..write('id: $id, ')
          ..write('workOrderId: $workOrderId, ')
          ..write('taskId: $taskId, ')
          ..write('kind: $kind, ')
          ..write('field: $field, ')
          ..write('status: $status, ')
          ..write('resolution: $resolution, ')
          ..write('seenAt: $seenAt')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
    id,
    workOrderId,
    taskId,
    kind,
    field,
    status,
    resolution,
    seenAt,
  );
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is SyncConflictEntry &&
          other.id == this.id &&
          other.workOrderId == this.workOrderId &&
          other.taskId == this.taskId &&
          other.kind == this.kind &&
          other.field == this.field &&
          other.status == this.status &&
          other.resolution == this.resolution &&
          other.seenAt == this.seenAt);
}

class SyncConflictsCompanion extends UpdateCompanion<SyncConflictEntry> {
  final Value<String> id;
  final Value<String> workOrderId;
  final Value<String?> taskId;
  final Value<String?> kind;
  final Value<String?> field;
  final Value<String> status;
  final Value<String?> resolution;
  final Value<DateTime> seenAt;
  final Value<int> rowid;
  const SyncConflictsCompanion({
    this.id = const Value.absent(),
    this.workOrderId = const Value.absent(),
    this.taskId = const Value.absent(),
    this.kind = const Value.absent(),
    this.field = const Value.absent(),
    this.status = const Value.absent(),
    this.resolution = const Value.absent(),
    this.seenAt = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  SyncConflictsCompanion.insert({
    required String id,
    required String workOrderId,
    this.taskId = const Value.absent(),
    this.kind = const Value.absent(),
    this.field = const Value.absent(),
    this.status = const Value.absent(),
    this.resolution = const Value.absent(),
    required DateTime seenAt,
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       workOrderId = Value(workOrderId),
       seenAt = Value(seenAt);
  static Insertable<SyncConflictEntry> custom({
    Expression<String>? id,
    Expression<String>? workOrderId,
    Expression<String>? taskId,
    Expression<String>? kind,
    Expression<String>? field,
    Expression<String>? status,
    Expression<String>? resolution,
    Expression<DateTime>? seenAt,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (workOrderId != null) 'work_order_id': workOrderId,
      if (taskId != null) 'task_id': taskId,
      if (kind != null) 'kind': kind,
      if (field != null) 'field': field,
      if (status != null) 'status': status,
      if (resolution != null) 'resolution': resolution,
      if (seenAt != null) 'seen_at': seenAt,
      if (rowid != null) 'rowid': rowid,
    });
  }

  SyncConflictsCompanion copyWith({
    Value<String>? id,
    Value<String>? workOrderId,
    Value<String?>? taskId,
    Value<String?>? kind,
    Value<String?>? field,
    Value<String>? status,
    Value<String?>? resolution,
    Value<DateTime>? seenAt,
    Value<int>? rowid,
  }) {
    return SyncConflictsCompanion(
      id: id ?? this.id,
      workOrderId: workOrderId ?? this.workOrderId,
      taskId: taskId ?? this.taskId,
      kind: kind ?? this.kind,
      field: field ?? this.field,
      status: status ?? this.status,
      resolution: resolution ?? this.resolution,
      seenAt: seenAt ?? this.seenAt,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (workOrderId.present) {
      map['work_order_id'] = Variable<String>(workOrderId.value);
    }
    if (taskId.present) {
      map['task_id'] = Variable<String>(taskId.value);
    }
    if (kind.present) {
      map['kind'] = Variable<String>(kind.value);
    }
    if (field.present) {
      map['field'] = Variable<String>(field.value);
    }
    if (status.present) {
      map['status'] = Variable<String>(status.value);
    }
    if (resolution.present) {
      map['resolution'] = Variable<String>(resolution.value);
    }
    if (seenAt.present) {
      map['seen_at'] = Variable<DateTime>(seenAt.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('SyncConflictsCompanion(')
          ..write('id: $id, ')
          ..write('workOrderId: $workOrderId, ')
          ..write('taskId: $taskId, ')
          ..write('kind: $kind, ')
          ..write('field: $field, ')
          ..write('status: $status, ')
          ..write('resolution: $resolution, ')
          ..write('seenAt: $seenAt, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

abstract class _$AppDatabase extends GeneratedDatabase {
  _$AppDatabase(QueryExecutor e) : super(e);
  $AppDatabaseManager get managers => $AppDatabaseManager(this);
  late final $LocalUsersTable localUsers = $LocalUsersTable(this);
  late final $SyncStateEntriesTable syncStateEntries = $SyncStateEntriesTable(
    this,
  );
  late final $EquipmentItemsTable equipmentItems = $EquipmentItemsTable(this);
  late final $MetersTable meters = $MetersTable(this);
  late final $MeterReadingsTable meterReadings = $MeterReadingsTable(this);
  late final $EquipmentDocumentsTable equipmentDocuments =
      $EquipmentDocumentsTable(this);
  late final $EquipmentHistoryEntriesTable equipmentHistoryEntries =
      $EquipmentHistoryEntriesTable(this);
  late final $WorkOrdersTable workOrders = $WorkOrdersTable(this);
  late final $WorkOrderTasksTable workOrderTasks = $WorkOrderTasksTable(this);
  late final $LockoutStepsTable lockoutSteps = $LockoutStepsTable(this);
  late final $LaborEntriesTable laborEntries = $LaborEntriesTable(this);
  late final $AttachmentsTable attachments = $AttachmentsTable(this);
  late final $FailureCodesTable failureCodes = $FailureCodesTable(this);
  late final $PartsTable parts = $PartsTable(this);
  late final $EquipmentPartsTable equipmentParts = $EquipmentPartsTable(this);
  late final $WorkOrderPartLinesTable workOrderPartLines =
      $WorkOrderPartLinesTable(this);
  late final $StockMovementsTable stockMovements = $StockMovementsTable(this);
  late final $WorkRequestsTable workRequests = $WorkRequestsTable(this);
  late final $PendingOperationsTable pendingOperations =
      $PendingOperationsTable(this);
  late final $SyncConflictsTable syncConflicts = $SyncConflictsTable(this);
  @override
  Iterable<TableInfo<Table, Object?>> get allTables =>
      allSchemaEntities.whereType<TableInfo<Table, Object?>>();
  @override
  List<DatabaseSchemaEntity> get allSchemaEntities => [
    localUsers,
    syncStateEntries,
    equipmentItems,
    meters,
    meterReadings,
    equipmentDocuments,
    equipmentHistoryEntries,
    workOrders,
    workOrderTasks,
    lockoutSteps,
    laborEntries,
    attachments,
    failureCodes,
    parts,
    equipmentParts,
    workOrderPartLines,
    stockMovements,
    workRequests,
    pendingOperations,
    syncConflicts,
  ];
  @override
  DriftDatabaseOptions get options =>
      const DriftDatabaseOptions(storeDateTimeAsText: true);
}

typedef $$LocalUsersTableCreateCompanionBuilder = LocalUsersCompanion Function({
  required String id,
  required String email,
  required String firstName,
  required String lastName,
  Value<String?> siteId,
  Value<String?> siteCode,
  Value<String?> siteName,
  required String rolesJson,
  required String permissionsJson,
  Value<String> preferredLanguage,
  Value<int> rowid,
});
typedef $$LocalUsersTableUpdateCompanionBuilder = LocalUsersCompanion Function({
  Value<String> id,
  Value<String> email,
  Value<String> firstName,
  Value<String> lastName,
  Value<String?> siteId,
  Value<String?> siteCode,
  Value<String?> siteName,
  Value<String> rolesJson,
  Value<String> permissionsJson,
  Value<String> preferredLanguage,
  Value<int> rowid,
});

class $$LocalUsersTableFilterComposer
    extends Composer<_$AppDatabase, $LocalUsersTable> {
  $$LocalUsersTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get email => $composableBuilder(
    column: $table.email,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get firstName => $composableBuilder(
    column: $table.firstName,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get lastName => $composableBuilder(
    column: $table.lastName,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get siteId => $composableBuilder(
    column: $table.siteId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get siteCode => $composableBuilder(
    column: $table.siteCode,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get siteName => $composableBuilder(
    column: $table.siteName,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get rolesJson => $composableBuilder(
    column: $table.rolesJson,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get permissionsJson => $composableBuilder(
    column: $table.permissionsJson,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get preferredLanguage => $composableBuilder(
    column: $table.preferredLanguage,
    builder: (column) => ColumnFilters(column),
  );
}

class $$LocalUsersTableOrderingComposer
    extends Composer<_$AppDatabase, $LocalUsersTable> {
  $$LocalUsersTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get email => $composableBuilder(
    column: $table.email,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get firstName => $composableBuilder(
    column: $table.firstName,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get lastName => $composableBuilder(
    column: $table.lastName,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get siteId => $composableBuilder(
    column: $table.siteId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get siteCode => $composableBuilder(
    column: $table.siteCode,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get siteName => $composableBuilder(
    column: $table.siteName,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get rolesJson => $composableBuilder(
    column: $table.rolesJson,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get permissionsJson => $composableBuilder(
    column: $table.permissionsJson,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get preferredLanguage => $composableBuilder(
    column: $table.preferredLanguage,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$LocalUsersTableAnnotationComposer
    extends Composer<_$AppDatabase, $LocalUsersTable> {
  $$LocalUsersTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get email =>
      $composableBuilder(column: $table.email, builder: (column) => column);

  GeneratedColumn<String> get firstName =>
      $composableBuilder(column: $table.firstName, builder: (column) => column);

  GeneratedColumn<String> get lastName =>
      $composableBuilder(column: $table.lastName, builder: (column) => column);

  GeneratedColumn<String> get siteId =>
      $composableBuilder(column: $table.siteId, builder: (column) => column);

  GeneratedColumn<String> get siteCode =>
      $composableBuilder(column: $table.siteCode, builder: (column) => column);

  GeneratedColumn<String> get siteName =>
      $composableBuilder(column: $table.siteName, builder: (column) => column);

  GeneratedColumn<String> get rolesJson =>
      $composableBuilder(column: $table.rolesJson, builder: (column) => column);

  GeneratedColumn<String> get permissionsJson => $composableBuilder(
    column: $table.permissionsJson,
    builder: (column) => column,
  );

  GeneratedColumn<String> get preferredLanguage => $composableBuilder(
    column: $table.preferredLanguage,
    builder: (column) => column,
  );
}

class $$LocalUsersTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $LocalUsersTable,
          LocalUser,
          $$LocalUsersTableFilterComposer,
          $$LocalUsersTableOrderingComposer,
          $$LocalUsersTableAnnotationComposer,
          $$LocalUsersTableCreateCompanionBuilder,
          $$LocalUsersTableUpdateCompanionBuilder,
          (
            LocalUser,
            BaseReferences<_$AppDatabase, $LocalUsersTable, LocalUser>,
          ),
          LocalUser,
          PrefetchHooks Function()
        > {
  $$LocalUsersTableTableManager(_$AppDatabase db, $LocalUsersTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$LocalUsersTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$LocalUsersTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$LocalUsersTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> email = const Value.absent(),
                Value<String> firstName = const Value.absent(),
                Value<String> lastName = const Value.absent(),
                Value<String?> siteId = const Value.absent(),
                Value<String?> siteCode = const Value.absent(),
                Value<String?> siteName = const Value.absent(),
                Value<String> rolesJson = const Value.absent(),
                Value<String> permissionsJson = const Value.absent(),
                Value<String> preferredLanguage = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => LocalUsersCompanion(
                id: id,
                email: email,
                firstName: firstName,
                lastName: lastName,
                siteId: siteId,
                siteCode: siteCode,
                siteName: siteName,
                rolesJson: rolesJson,
                permissionsJson: permissionsJson,
                preferredLanguage: preferredLanguage,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String email,
                required String firstName,
                required String lastName,
                Value<String?> siteId = const Value.absent(),
                Value<String?> siteCode = const Value.absent(),
                Value<String?> siteName = const Value.absent(),
                required String rolesJson,
                required String permissionsJson,
                Value<String> preferredLanguage = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => LocalUsersCompanion.insert(
                id: id,
                email: email,
                firstName: firstName,
                lastName: lastName,
                siteId: siteId,
                siteCode: siteCode,
                siteName: siteName,
                rolesJson: rolesJson,
                permissionsJson: permissionsJson,
                preferredLanguage: preferredLanguage,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$LocalUsersTable, LocalUser>(table),
                  BaseReferences<_$AppDatabase, $LocalUsersTable, LocalUser>(
                    db,
                    table,
                    e,
                  ),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$LocalUsersTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $LocalUsersTable,
      LocalUser,
      $$LocalUsersTableFilterComposer,
      $$LocalUsersTableOrderingComposer,
      $$LocalUsersTableAnnotationComposer,
      $$LocalUsersTableCreateCompanionBuilder,
      $$LocalUsersTableUpdateCompanionBuilder,
      (LocalUser, BaseReferences<_$AppDatabase, $LocalUsersTable, LocalUser>),
      LocalUser,
      PrefetchHooks Function()
    >;
typedef $$SyncStateEntriesTableCreateCompanionBuilder =
    SyncStateEntriesCompanion Function({
      required String key,
      required String value,
      Value<int> rowid,
    });
typedef $$SyncStateEntriesTableUpdateCompanionBuilder =
    SyncStateEntriesCompanion Function({
      Value<String> key,
      Value<String> value,
      Value<int> rowid,
    });

class $$SyncStateEntriesTableFilterComposer
    extends Composer<_$AppDatabase, $SyncStateEntriesTable> {
  $$SyncStateEntriesTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get key => $composableBuilder(
    column: $table.key,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get value => $composableBuilder(
    column: $table.value,
    builder: (column) => ColumnFilters(column),
  );
}

class $$SyncStateEntriesTableOrderingComposer
    extends Composer<_$AppDatabase, $SyncStateEntriesTable> {
  $$SyncStateEntriesTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get key => $composableBuilder(
    column: $table.key,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get value => $composableBuilder(
    column: $table.value,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$SyncStateEntriesTableAnnotationComposer
    extends Composer<_$AppDatabase, $SyncStateEntriesTable> {
  $$SyncStateEntriesTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get key =>
      $composableBuilder(column: $table.key, builder: (column) => column);

  GeneratedColumn<String> get value =>
      $composableBuilder(column: $table.value, builder: (column) => column);
}

class $$SyncStateEntriesTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $SyncStateEntriesTable,
          SyncStateEntry,
          $$SyncStateEntriesTableFilterComposer,
          $$SyncStateEntriesTableOrderingComposer,
          $$SyncStateEntriesTableAnnotationComposer,
          $$SyncStateEntriesTableCreateCompanionBuilder,
          $$SyncStateEntriesTableUpdateCompanionBuilder,
          (
            SyncStateEntry,
            BaseReferences<
              _$AppDatabase,
              $SyncStateEntriesTable,
              SyncStateEntry
            >,
          ),
          SyncStateEntry,
          PrefetchHooks Function()
        > {
  $$SyncStateEntriesTableTableManager(
    _$AppDatabase db,
    $SyncStateEntriesTable table,
  ) : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$SyncStateEntriesTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$SyncStateEntriesTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$SyncStateEntriesTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback: ({
            Value<String> key = const Value.absent(),
            Value<String> value = const Value.absent(),
            Value<int> rowid = const Value.absent(),
          }) => SyncStateEntriesCompanion(key: key, value: value, rowid: rowid),
          createCompanionCallback:
              ({
                required String key,
                required String value,
                Value<int> rowid = const Value.absent(),
              }) => SyncStateEntriesCompanion.insert(
                key: key,
                value: value,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$SyncStateEntriesTable, SyncStateEntry>(table),
                  BaseReferences<
                    _$AppDatabase,
                    $SyncStateEntriesTable,
                    SyncStateEntry
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$SyncStateEntriesTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $SyncStateEntriesTable,
      SyncStateEntry,
      $$SyncStateEntriesTableFilterComposer,
      $$SyncStateEntriesTableOrderingComposer,
      $$SyncStateEntriesTableAnnotationComposer,
      $$SyncStateEntriesTableCreateCompanionBuilder,
      $$SyncStateEntriesTableUpdateCompanionBuilder,
      (
        SyncStateEntry,
        BaseReferences<_$AppDatabase, $SyncStateEntriesTable, SyncStateEntry>,
      ),
      SyncStateEntry,
      PrefetchHooks Function()
    >;
typedef $$EquipmentItemsTableCreateCompanionBuilder =
    EquipmentItemsCompanion Function({
      required String id,
      required String code,
      required String name,
      Value<String?> family,
      Value<String?> criticality,
      required String status,
      Value<String?> siteId,
      Value<String?> siteCode,
      Value<String?> areaName,
      Value<String?> parentId,
      Value<String?> brand,
      Value<String?> model,
      Value<String?> serialNumber,
      Value<String?> qrToken,
      Value<int?> serverVersion,
      Value<DateTime?> detailsSyncedAt,
      Value<int> rowid,
    });
typedef $$EquipmentItemsTableUpdateCompanionBuilder =
    EquipmentItemsCompanion Function({
      Value<String> id,
      Value<String> code,
      Value<String> name,
      Value<String?> family,
      Value<String?> criticality,
      Value<String> status,
      Value<String?> siteId,
      Value<String?> siteCode,
      Value<String?> areaName,
      Value<String?> parentId,
      Value<String?> brand,
      Value<String?> model,
      Value<String?> serialNumber,
      Value<String?> qrToken,
      Value<int?> serverVersion,
      Value<DateTime?> detailsSyncedAt,
      Value<int> rowid,
    });

class $$EquipmentItemsTableFilterComposer
    extends Composer<_$AppDatabase, $EquipmentItemsTable> {
  $$EquipmentItemsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get code => $composableBuilder(
    column: $table.code,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get name => $composableBuilder(
    column: $table.name,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get family => $composableBuilder(
    column: $table.family,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get criticality => $composableBuilder(
    column: $table.criticality,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get status => $composableBuilder(
    column: $table.status,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get siteId => $composableBuilder(
    column: $table.siteId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get siteCode => $composableBuilder(
    column: $table.siteCode,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get areaName => $composableBuilder(
    column: $table.areaName,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get parentId => $composableBuilder(
    column: $table.parentId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get brand => $composableBuilder(
    column: $table.brand,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get model => $composableBuilder(
    column: $table.model,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get serialNumber => $composableBuilder(
    column: $table.serialNumber,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get qrToken => $composableBuilder(
    column: $table.qrToken,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get serverVersion => $composableBuilder(
    column: $table.serverVersion,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get detailsSyncedAt => $composableBuilder(
    column: $table.detailsSyncedAt,
    builder: (column) => ColumnFilters(column),
  );
}

class $$EquipmentItemsTableOrderingComposer
    extends Composer<_$AppDatabase, $EquipmentItemsTable> {
  $$EquipmentItemsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get code => $composableBuilder(
    column: $table.code,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get name => $composableBuilder(
    column: $table.name,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get family => $composableBuilder(
    column: $table.family,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get criticality => $composableBuilder(
    column: $table.criticality,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get status => $composableBuilder(
    column: $table.status,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get siteId => $composableBuilder(
    column: $table.siteId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get siteCode => $composableBuilder(
    column: $table.siteCode,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get areaName => $composableBuilder(
    column: $table.areaName,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get parentId => $composableBuilder(
    column: $table.parentId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get brand => $composableBuilder(
    column: $table.brand,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get model => $composableBuilder(
    column: $table.model,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get serialNumber => $composableBuilder(
    column: $table.serialNumber,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get qrToken => $composableBuilder(
    column: $table.qrToken,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get serverVersion => $composableBuilder(
    column: $table.serverVersion,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get detailsSyncedAt => $composableBuilder(
    column: $table.detailsSyncedAt,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$EquipmentItemsTableAnnotationComposer
    extends Composer<_$AppDatabase, $EquipmentItemsTable> {
  $$EquipmentItemsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get code =>
      $composableBuilder(column: $table.code, builder: (column) => column);

  GeneratedColumn<String> get name =>
      $composableBuilder(column: $table.name, builder: (column) => column);

  GeneratedColumn<String> get family =>
      $composableBuilder(column: $table.family, builder: (column) => column);

  GeneratedColumn<String> get criticality => $composableBuilder(
    column: $table.criticality,
    builder: (column) => column,
  );

  GeneratedColumn<String> get status =>
      $composableBuilder(column: $table.status, builder: (column) => column);

  GeneratedColumn<String> get siteId =>
      $composableBuilder(column: $table.siteId, builder: (column) => column);

  GeneratedColumn<String> get siteCode =>
      $composableBuilder(column: $table.siteCode, builder: (column) => column);

  GeneratedColumn<String> get areaName =>
      $composableBuilder(column: $table.areaName, builder: (column) => column);

  GeneratedColumn<String> get parentId =>
      $composableBuilder(column: $table.parentId, builder: (column) => column);

  GeneratedColumn<String> get brand =>
      $composableBuilder(column: $table.brand, builder: (column) => column);

  GeneratedColumn<String> get model =>
      $composableBuilder(column: $table.model, builder: (column) => column);

  GeneratedColumn<String> get serialNumber => $composableBuilder(
    column: $table.serialNumber,
    builder: (column) => column,
  );

  GeneratedColumn<String> get qrToken =>
      $composableBuilder(column: $table.qrToken, builder: (column) => column);

  GeneratedColumn<int> get serverVersion => $composableBuilder(
    column: $table.serverVersion,
    builder: (column) => column,
  );

  GeneratedColumn<DateTime> get detailsSyncedAt => $composableBuilder(
    column: $table.detailsSyncedAt,
    builder: (column) => column,
  );
}

class $$EquipmentItemsTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $EquipmentItemsTable,
          EquipmentItem,
          $$EquipmentItemsTableFilterComposer,
          $$EquipmentItemsTableOrderingComposer,
          $$EquipmentItemsTableAnnotationComposer,
          $$EquipmentItemsTableCreateCompanionBuilder,
          $$EquipmentItemsTableUpdateCompanionBuilder,
          (
            EquipmentItem,
            BaseReferences<_$AppDatabase, $EquipmentItemsTable, EquipmentItem>,
          ),
          EquipmentItem,
          PrefetchHooks Function()
        > {
  $$EquipmentItemsTableTableManager(
    _$AppDatabase db,
    $EquipmentItemsTable table,
  ) : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$EquipmentItemsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$EquipmentItemsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$EquipmentItemsTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> code = const Value.absent(),
                Value<String> name = const Value.absent(),
                Value<String?> family = const Value.absent(),
                Value<String?> criticality = const Value.absent(),
                Value<String> status = const Value.absent(),
                Value<String?> siteId = const Value.absent(),
                Value<String?> siteCode = const Value.absent(),
                Value<String?> areaName = const Value.absent(),
                Value<String?> parentId = const Value.absent(),
                Value<String?> brand = const Value.absent(),
                Value<String?> model = const Value.absent(),
                Value<String?> serialNumber = const Value.absent(),
                Value<String?> qrToken = const Value.absent(),
                Value<int?> serverVersion = const Value.absent(),
                Value<DateTime?> detailsSyncedAt = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => EquipmentItemsCompanion(
                id: id,
                code: code,
                name: name,
                family: family,
                criticality: criticality,
                status: status,
                siteId: siteId,
                siteCode: siteCode,
                areaName: areaName,
                parentId: parentId,
                brand: brand,
                model: model,
                serialNumber: serialNumber,
                qrToken: qrToken,
                serverVersion: serverVersion,
                detailsSyncedAt: detailsSyncedAt,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String code,
                required String name,
                Value<String?> family = const Value.absent(),
                Value<String?> criticality = const Value.absent(),
                required String status,
                Value<String?> siteId = const Value.absent(),
                Value<String?> siteCode = const Value.absent(),
                Value<String?> areaName = const Value.absent(),
                Value<String?> parentId = const Value.absent(),
                Value<String?> brand = const Value.absent(),
                Value<String?> model = const Value.absent(),
                Value<String?> serialNumber = const Value.absent(),
                Value<String?> qrToken = const Value.absent(),
                Value<int?> serverVersion = const Value.absent(),
                Value<DateTime?> detailsSyncedAt = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => EquipmentItemsCompanion.insert(
                id: id,
                code: code,
                name: name,
                family: family,
                criticality: criticality,
                status: status,
                siteId: siteId,
                siteCode: siteCode,
                areaName: areaName,
                parentId: parentId,
                brand: brand,
                model: model,
                serialNumber: serialNumber,
                qrToken: qrToken,
                serverVersion: serverVersion,
                detailsSyncedAt: detailsSyncedAt,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$EquipmentItemsTable, EquipmentItem>(table),
                  BaseReferences<
                    _$AppDatabase,
                    $EquipmentItemsTable,
                    EquipmentItem
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$EquipmentItemsTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $EquipmentItemsTable,
      EquipmentItem,
      $$EquipmentItemsTableFilterComposer,
      $$EquipmentItemsTableOrderingComposer,
      $$EquipmentItemsTableAnnotationComposer,
      $$EquipmentItemsTableCreateCompanionBuilder,
      $$EquipmentItemsTableUpdateCompanionBuilder,
      (
        EquipmentItem,
        BaseReferences<_$AppDatabase, $EquipmentItemsTable, EquipmentItem>,
      ),
      EquipmentItem,
      PrefetchHooks Function()
    >;
typedef $$MetersTableCreateCompanionBuilder = MetersCompanion Function({
  required String id,
  required String equipmentId,
  required String name,
  required String kind,
  required String unit,
  Value<double?> currentValue,
  Value<DateTime?> lastReadingAt,
  Value<int?> serverVersion,
  Value<int> rowid,
});
typedef $$MetersTableUpdateCompanionBuilder = MetersCompanion Function({
  Value<String> id,
  Value<String> equipmentId,
  Value<String> name,
  Value<String> kind,
  Value<String> unit,
  Value<double?> currentValue,
  Value<DateTime?> lastReadingAt,
  Value<int?> serverVersion,
  Value<int> rowid,
});

class $$MetersTableFilterComposer
    extends Composer<_$AppDatabase, $MetersTable> {
  $$MetersTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get name => $composableBuilder(
    column: $table.name,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get kind => $composableBuilder(
    column: $table.kind,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get unit => $composableBuilder(
    column: $table.unit,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<double> get currentValue => $composableBuilder(
    column: $table.currentValue,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get lastReadingAt => $composableBuilder(
    column: $table.lastReadingAt,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get serverVersion => $composableBuilder(
    column: $table.serverVersion,
    builder: (column) => ColumnFilters(column),
  );
}

class $$MetersTableOrderingComposer
    extends Composer<_$AppDatabase, $MetersTable> {
  $$MetersTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get name => $composableBuilder(
    column: $table.name,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get kind => $composableBuilder(
    column: $table.kind,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get unit => $composableBuilder(
    column: $table.unit,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<double> get currentValue => $composableBuilder(
    column: $table.currentValue,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get lastReadingAt => $composableBuilder(
    column: $table.lastReadingAt,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get serverVersion => $composableBuilder(
    column: $table.serverVersion,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$MetersTableAnnotationComposer
    extends Composer<_$AppDatabase, $MetersTable> {
  $$MetersTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get name =>
      $composableBuilder(column: $table.name, builder: (column) => column);

  GeneratedColumn<String> get kind =>
      $composableBuilder(column: $table.kind, builder: (column) => column);

  GeneratedColumn<String> get unit =>
      $composableBuilder(column: $table.unit, builder: (column) => column);

  GeneratedColumn<double> get currentValue => $composableBuilder(
    column: $table.currentValue,
    builder: (column) => column,
  );

  GeneratedColumn<DateTime> get lastReadingAt => $composableBuilder(
    column: $table.lastReadingAt,
    builder: (column) => column,
  );

  GeneratedColumn<int> get serverVersion => $composableBuilder(
    column: $table.serverVersion,
    builder: (column) => column,
  );
}

class $$MetersTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $MetersTable,
          Meter,
          $$MetersTableFilterComposer,
          $$MetersTableOrderingComposer,
          $$MetersTableAnnotationComposer,
          $$MetersTableCreateCompanionBuilder,
          $$MetersTableUpdateCompanionBuilder,
          (Meter, BaseReferences<_$AppDatabase, $MetersTable, Meter>),
          Meter,
          PrefetchHooks Function()
        > {
  $$MetersTableTableManager(_$AppDatabase db, $MetersTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$MetersTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$MetersTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$MetersTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> equipmentId = const Value.absent(),
                Value<String> name = const Value.absent(),
                Value<String> kind = const Value.absent(),
                Value<String> unit = const Value.absent(),
                Value<double?> currentValue = const Value.absent(),
                Value<DateTime?> lastReadingAt = const Value.absent(),
                Value<int?> serverVersion = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => MetersCompanion(
                id: id,
                equipmentId: equipmentId,
                name: name,
                kind: kind,
                unit: unit,
                currentValue: currentValue,
                lastReadingAt: lastReadingAt,
                serverVersion: serverVersion,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String equipmentId,
                required String name,
                required String kind,
                required String unit,
                Value<double?> currentValue = const Value.absent(),
                Value<DateTime?> lastReadingAt = const Value.absent(),
                Value<int?> serverVersion = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => MetersCompanion.insert(
                id: id,
                equipmentId: equipmentId,
                name: name,
                kind: kind,
                unit: unit,
                currentValue: currentValue,
                lastReadingAt: lastReadingAt,
                serverVersion: serverVersion,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$MetersTable, Meter>(table),
                  BaseReferences<_$AppDatabase, $MetersTable, Meter>(
                    db,
                    table,
                    e,
                  ),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$MetersTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $MetersTable,
      Meter,
      $$MetersTableFilterComposer,
      $$MetersTableOrderingComposer,
      $$MetersTableAnnotationComposer,
      $$MetersTableCreateCompanionBuilder,
      $$MetersTableUpdateCompanionBuilder,
      (Meter, BaseReferences<_$AppDatabase, $MetersTable, Meter>),
      Meter,
      PrefetchHooks Function()
    >;
typedef $$MeterReadingsTableCreateCompanionBuilder =
    MeterReadingsCompanion Function({
      required String id,
      required String meterId,
      required double value,
      required DateTime readAt,
      Value<bool> pending,
      Value<int> rowid,
    });
typedef $$MeterReadingsTableUpdateCompanionBuilder =
    MeterReadingsCompanion Function({
      Value<String> id,
      Value<String> meterId,
      Value<double> value,
      Value<DateTime> readAt,
      Value<bool> pending,
      Value<int> rowid,
    });

class $$MeterReadingsTableFilterComposer
    extends Composer<_$AppDatabase, $MeterReadingsTable> {
  $$MeterReadingsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get meterId => $composableBuilder(
    column: $table.meterId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<double> get value => $composableBuilder(
    column: $table.value,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get readAt => $composableBuilder(
    column: $table.readAt,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<bool> get pending => $composableBuilder(
    column: $table.pending,
    builder: (column) => ColumnFilters(column),
  );
}

class $$MeterReadingsTableOrderingComposer
    extends Composer<_$AppDatabase, $MeterReadingsTable> {
  $$MeterReadingsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get meterId => $composableBuilder(
    column: $table.meterId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<double> get value => $composableBuilder(
    column: $table.value,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get readAt => $composableBuilder(
    column: $table.readAt,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<bool> get pending => $composableBuilder(
    column: $table.pending,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$MeterReadingsTableAnnotationComposer
    extends Composer<_$AppDatabase, $MeterReadingsTable> {
  $$MeterReadingsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get meterId =>
      $composableBuilder(column: $table.meterId, builder: (column) => column);

  GeneratedColumn<double> get value =>
      $composableBuilder(column: $table.value, builder: (column) => column);

  GeneratedColumn<DateTime> get readAt =>
      $composableBuilder(column: $table.readAt, builder: (column) => column);

  GeneratedColumn<bool> get pending =>
      $composableBuilder(column: $table.pending, builder: (column) => column);
}

class $$MeterReadingsTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $MeterReadingsTable,
          MeterReading,
          $$MeterReadingsTableFilterComposer,
          $$MeterReadingsTableOrderingComposer,
          $$MeterReadingsTableAnnotationComposer,
          $$MeterReadingsTableCreateCompanionBuilder,
          $$MeterReadingsTableUpdateCompanionBuilder,
          (
            MeterReading,
            BaseReferences<_$AppDatabase, $MeterReadingsTable, MeterReading>,
          ),
          MeterReading,
          PrefetchHooks Function()
        > {
  $$MeterReadingsTableTableManager(_$AppDatabase db, $MeterReadingsTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$MeterReadingsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$MeterReadingsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$MeterReadingsTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> meterId = const Value.absent(),
                Value<double> value = const Value.absent(),
                Value<DateTime> readAt = const Value.absent(),
                Value<bool> pending = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => MeterReadingsCompanion(
                id: id,
                meterId: meterId,
                value: value,
                readAt: readAt,
                pending: pending,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String meterId,
                required double value,
                required DateTime readAt,
                Value<bool> pending = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => MeterReadingsCompanion.insert(
                id: id,
                meterId: meterId,
                value: value,
                readAt: readAt,
                pending: pending,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$MeterReadingsTable, MeterReading>(table),
                  BaseReferences<
                    _$AppDatabase,
                    $MeterReadingsTable,
                    MeterReading
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$MeterReadingsTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $MeterReadingsTable,
      MeterReading,
      $$MeterReadingsTableFilterComposer,
      $$MeterReadingsTableOrderingComposer,
      $$MeterReadingsTableAnnotationComposer,
      $$MeterReadingsTableCreateCompanionBuilder,
      $$MeterReadingsTableUpdateCompanionBuilder,
      (
        MeterReading,
        BaseReferences<_$AppDatabase, $MeterReadingsTable, MeterReading>,
      ),
      MeterReading,
      PrefetchHooks Function()
    >;
typedef $$EquipmentDocumentsTableCreateCompanionBuilder =
    EquipmentDocumentsCompanion Function({
      required String id,
      required String equipmentId,
      Value<String?> docType,
      required String title,
      required String fileName,
      required String contentType,
      required int sizeBytes,
      Value<String?> localPath,
      Value<DateTime?> lastOpenedAt,
      Value<int> rowid,
    });
typedef $$EquipmentDocumentsTableUpdateCompanionBuilder =
    EquipmentDocumentsCompanion Function({
      Value<String> id,
      Value<String> equipmentId,
      Value<String?> docType,
      Value<String> title,
      Value<String> fileName,
      Value<String> contentType,
      Value<int> sizeBytes,
      Value<String?> localPath,
      Value<DateTime?> lastOpenedAt,
      Value<int> rowid,
    });

class $$EquipmentDocumentsTableFilterComposer
    extends Composer<_$AppDatabase, $EquipmentDocumentsTable> {
  $$EquipmentDocumentsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get docType => $composableBuilder(
    column: $table.docType,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get title => $composableBuilder(
    column: $table.title,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get fileName => $composableBuilder(
    column: $table.fileName,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get contentType => $composableBuilder(
    column: $table.contentType,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get sizeBytes => $composableBuilder(
    column: $table.sizeBytes,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get localPath => $composableBuilder(
    column: $table.localPath,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get lastOpenedAt => $composableBuilder(
    column: $table.lastOpenedAt,
    builder: (column) => ColumnFilters(column),
  );
}

class $$EquipmentDocumentsTableOrderingComposer
    extends Composer<_$AppDatabase, $EquipmentDocumentsTable> {
  $$EquipmentDocumentsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get docType => $composableBuilder(
    column: $table.docType,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get title => $composableBuilder(
    column: $table.title,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get fileName => $composableBuilder(
    column: $table.fileName,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get contentType => $composableBuilder(
    column: $table.contentType,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get sizeBytes => $composableBuilder(
    column: $table.sizeBytes,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get localPath => $composableBuilder(
    column: $table.localPath,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get lastOpenedAt => $composableBuilder(
    column: $table.lastOpenedAt,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$EquipmentDocumentsTableAnnotationComposer
    extends Composer<_$AppDatabase, $EquipmentDocumentsTable> {
  $$EquipmentDocumentsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get docType =>
      $composableBuilder(column: $table.docType, builder: (column) => column);

  GeneratedColumn<String> get title =>
      $composableBuilder(column: $table.title, builder: (column) => column);

  GeneratedColumn<String> get fileName =>
      $composableBuilder(column: $table.fileName, builder: (column) => column);

  GeneratedColumn<String> get contentType => $composableBuilder(
    column: $table.contentType,
    builder: (column) => column,
  );

  GeneratedColumn<int> get sizeBytes =>
      $composableBuilder(column: $table.sizeBytes, builder: (column) => column);

  GeneratedColumn<String> get localPath =>
      $composableBuilder(column: $table.localPath, builder: (column) => column);

  GeneratedColumn<DateTime> get lastOpenedAt => $composableBuilder(
    column: $table.lastOpenedAt,
    builder: (column) => column,
  );
}

class $$EquipmentDocumentsTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $EquipmentDocumentsTable,
          EquipmentDocument,
          $$EquipmentDocumentsTableFilterComposer,
          $$EquipmentDocumentsTableOrderingComposer,
          $$EquipmentDocumentsTableAnnotationComposer,
          $$EquipmentDocumentsTableCreateCompanionBuilder,
          $$EquipmentDocumentsTableUpdateCompanionBuilder,
          (
            EquipmentDocument,
            BaseReferences<
              _$AppDatabase,
              $EquipmentDocumentsTable,
              EquipmentDocument
            >,
          ),
          EquipmentDocument,
          PrefetchHooks Function()
        > {
  $$EquipmentDocumentsTableTableManager(
    _$AppDatabase db,
    $EquipmentDocumentsTable table,
  ) : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$EquipmentDocumentsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$EquipmentDocumentsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$EquipmentDocumentsTableAnnotationComposer(
                $db: db,
                $table: table,
              ),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> equipmentId = const Value.absent(),
                Value<String?> docType = const Value.absent(),
                Value<String> title = const Value.absent(),
                Value<String> fileName = const Value.absent(),
                Value<String> contentType = const Value.absent(),
                Value<int> sizeBytes = const Value.absent(),
                Value<String?> localPath = const Value.absent(),
                Value<DateTime?> lastOpenedAt = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => EquipmentDocumentsCompanion(
                id: id,
                equipmentId: equipmentId,
                docType: docType,
                title: title,
                fileName: fileName,
                contentType: contentType,
                sizeBytes: sizeBytes,
                localPath: localPath,
                lastOpenedAt: lastOpenedAt,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String equipmentId,
                Value<String?> docType = const Value.absent(),
                required String title,
                required String fileName,
                required String contentType,
                required int sizeBytes,
                Value<String?> localPath = const Value.absent(),
                Value<DateTime?> lastOpenedAt = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => EquipmentDocumentsCompanion.insert(
                id: id,
                equipmentId: equipmentId,
                docType: docType,
                title: title,
                fileName: fileName,
                contentType: contentType,
                sizeBytes: sizeBytes,
                localPath: localPath,
                lastOpenedAt: lastOpenedAt,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$EquipmentDocumentsTable, EquipmentDocument>(
                    table,
                  ),
                  BaseReferences<
                    _$AppDatabase,
                    $EquipmentDocumentsTable,
                    EquipmentDocument
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$EquipmentDocumentsTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $EquipmentDocumentsTable,
      EquipmentDocument,
      $$EquipmentDocumentsTableFilterComposer,
      $$EquipmentDocumentsTableOrderingComposer,
      $$EquipmentDocumentsTableAnnotationComposer,
      $$EquipmentDocumentsTableCreateCompanionBuilder,
      $$EquipmentDocumentsTableUpdateCompanionBuilder,
      (
        EquipmentDocument,
        BaseReferences<
          _$AppDatabase,
          $EquipmentDocumentsTable,
          EquipmentDocument
        >,
      ),
      EquipmentDocument,
      PrefetchHooks Function()
    >;
typedef $$EquipmentHistoryEntriesTableCreateCompanionBuilder =
    EquipmentHistoryEntriesCompanion Function({
      required String id,
      required String equipmentId,
      required String kind,
      required DateTime occurredAt,
      Value<String?> reference,
      Value<String?> title,
      Value<String?> status,
      Value<double?> quantity,
      Value<int> rowid,
    });
typedef $$EquipmentHistoryEntriesTableUpdateCompanionBuilder =
    EquipmentHistoryEntriesCompanion Function({
      Value<String> id,
      Value<String> equipmentId,
      Value<String> kind,
      Value<DateTime> occurredAt,
      Value<String?> reference,
      Value<String?> title,
      Value<String?> status,
      Value<double?> quantity,
      Value<int> rowid,
    });

class $$EquipmentHistoryEntriesTableFilterComposer
    extends Composer<_$AppDatabase, $EquipmentHistoryEntriesTable> {
  $$EquipmentHistoryEntriesTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get kind => $composableBuilder(
    column: $table.kind,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get occurredAt => $composableBuilder(
    column: $table.occurredAt,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get reference => $composableBuilder(
    column: $table.reference,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get title => $composableBuilder(
    column: $table.title,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get status => $composableBuilder(
    column: $table.status,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<double> get quantity => $composableBuilder(
    column: $table.quantity,
    builder: (column) => ColumnFilters(column),
  );
}

class $$EquipmentHistoryEntriesTableOrderingComposer
    extends Composer<_$AppDatabase, $EquipmentHistoryEntriesTable> {
  $$EquipmentHistoryEntriesTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get kind => $composableBuilder(
    column: $table.kind,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get occurredAt => $composableBuilder(
    column: $table.occurredAt,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get reference => $composableBuilder(
    column: $table.reference,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get title => $composableBuilder(
    column: $table.title,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get status => $composableBuilder(
    column: $table.status,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<double> get quantity => $composableBuilder(
    column: $table.quantity,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$EquipmentHistoryEntriesTableAnnotationComposer
    extends Composer<_$AppDatabase, $EquipmentHistoryEntriesTable> {
  $$EquipmentHistoryEntriesTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get kind =>
      $composableBuilder(column: $table.kind, builder: (column) => column);

  GeneratedColumn<DateTime> get occurredAt => $composableBuilder(
    column: $table.occurredAt,
    builder: (column) => column,
  );

  GeneratedColumn<String> get reference =>
      $composableBuilder(column: $table.reference, builder: (column) => column);

  GeneratedColumn<String> get title =>
      $composableBuilder(column: $table.title, builder: (column) => column);

  GeneratedColumn<String> get status =>
      $composableBuilder(column: $table.status, builder: (column) => column);

  GeneratedColumn<double> get quantity =>
      $composableBuilder(column: $table.quantity, builder: (column) => column);
}

class $$EquipmentHistoryEntriesTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $EquipmentHistoryEntriesTable,
          EquipmentHistoryEntry,
          $$EquipmentHistoryEntriesTableFilterComposer,
          $$EquipmentHistoryEntriesTableOrderingComposer,
          $$EquipmentHistoryEntriesTableAnnotationComposer,
          $$EquipmentHistoryEntriesTableCreateCompanionBuilder,
          $$EquipmentHistoryEntriesTableUpdateCompanionBuilder,
          (
            EquipmentHistoryEntry,
            BaseReferences<
              _$AppDatabase,
              $EquipmentHistoryEntriesTable,
              EquipmentHistoryEntry
            >,
          ),
          EquipmentHistoryEntry,
          PrefetchHooks Function()
        > {
  $$EquipmentHistoryEntriesTableTableManager(
    _$AppDatabase db,
    $EquipmentHistoryEntriesTable table,
  ) : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$EquipmentHistoryEntriesTableFilterComposer(
                $db: db,
                $table: table,
              ),
          createOrderingComposer: () =>
              $$EquipmentHistoryEntriesTableOrderingComposer(
                $db: db,
                $table: table,
              ),
          createComputedFieldComposer: () =>
              $$EquipmentHistoryEntriesTableAnnotationComposer(
                $db: db,
                $table: table,
              ),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> equipmentId = const Value.absent(),
                Value<String> kind = const Value.absent(),
                Value<DateTime> occurredAt = const Value.absent(),
                Value<String?> reference = const Value.absent(),
                Value<String?> title = const Value.absent(),
                Value<String?> status = const Value.absent(),
                Value<double?> quantity = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => EquipmentHistoryEntriesCompanion(
                id: id,
                equipmentId: equipmentId,
                kind: kind,
                occurredAt: occurredAt,
                reference: reference,
                title: title,
                status: status,
                quantity: quantity,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String equipmentId,
                required String kind,
                required DateTime occurredAt,
                Value<String?> reference = const Value.absent(),
                Value<String?> title = const Value.absent(),
                Value<String?> status = const Value.absent(),
                Value<double?> quantity = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => EquipmentHistoryEntriesCompanion.insert(
                id: id,
                equipmentId: equipmentId,
                kind: kind,
                occurredAt: occurredAt,
                reference: reference,
                title: title,
                status: status,
                quantity: quantity,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<
                    $EquipmentHistoryEntriesTable,
                    EquipmentHistoryEntry
                  >(table),
                  BaseReferences<
                    _$AppDatabase,
                    $EquipmentHistoryEntriesTable,
                    EquipmentHistoryEntry
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$EquipmentHistoryEntriesTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $EquipmentHistoryEntriesTable,
      EquipmentHistoryEntry,
      $$EquipmentHistoryEntriesTableFilterComposer,
      $$EquipmentHistoryEntriesTableOrderingComposer,
      $$EquipmentHistoryEntriesTableAnnotationComposer,
      $$EquipmentHistoryEntriesTableCreateCompanionBuilder,
      $$EquipmentHistoryEntriesTableUpdateCompanionBuilder,
      (
        EquipmentHistoryEntry,
        BaseReferences<
          _$AppDatabase,
          $EquipmentHistoryEntriesTable,
          EquipmentHistoryEntry
        >,
      ),
      EquipmentHistoryEntry,
      PrefetchHooks Function()
    >;
typedef $$WorkOrdersTableCreateCompanionBuilder = WorkOrdersCompanion Function({
  required String id,
  required String number,
  required String title,
  required String type,
  required String priority,
  required String status,
  required String equipmentId,
  required String equipmentCode,
  required String equipmentName,
  Value<String?> equipmentCriticality,
  Value<String?> areaName,
  Value<DateTime?> plannedStart,
  Value<DateTime?> dueAt,
  Value<int?> estimatedMinutes,
  Value<String> assigneesJson,
  Value<bool> lotoRequired,
  Value<bool> lotoCompleted,
  Value<DateTime?> downtimeStart,
  Value<DateTime?> downtimeEnd,
  Value<String?> description,
  Value<String?> symptomCodeId,
  Value<String?> causeCodeId,
  Value<String?> remedyCodeId,
  Value<String?> actionReport,
  Value<DateTime?> machineRestartedAt,
  Value<String> allowedTransitionsJson,
  Value<String?> preventivePlanName,
  Value<String?> workRequestNumber,
  Value<int> tasksTotal,
  Value<int> tasksDone,
  Value<int?> serverVersion,
  Value<DateTime?> serverUpdatedAt,
  Value<DateTime?> removedAt,
  Value<int> rowid,
});
typedef $$WorkOrdersTableUpdateCompanionBuilder = WorkOrdersCompanion Function({
  Value<String> id,
  Value<String> number,
  Value<String> title,
  Value<String> type,
  Value<String> priority,
  Value<String> status,
  Value<String> equipmentId,
  Value<String> equipmentCode,
  Value<String> equipmentName,
  Value<String?> equipmentCriticality,
  Value<String?> areaName,
  Value<DateTime?> plannedStart,
  Value<DateTime?> dueAt,
  Value<int?> estimatedMinutes,
  Value<String> assigneesJson,
  Value<bool> lotoRequired,
  Value<bool> lotoCompleted,
  Value<DateTime?> downtimeStart,
  Value<DateTime?> downtimeEnd,
  Value<String?> description,
  Value<String?> symptomCodeId,
  Value<String?> causeCodeId,
  Value<String?> remedyCodeId,
  Value<String?> actionReport,
  Value<DateTime?> machineRestartedAt,
  Value<String> allowedTransitionsJson,
  Value<String?> preventivePlanName,
  Value<String?> workRequestNumber,
  Value<int> tasksTotal,
  Value<int> tasksDone,
  Value<int?> serverVersion,
  Value<DateTime?> serverUpdatedAt,
  Value<DateTime?> removedAt,
  Value<int> rowid,
});

class $$WorkOrdersTableFilterComposer
    extends Composer<_$AppDatabase, $WorkOrdersTable> {
  $$WorkOrdersTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get number => $composableBuilder(
    column: $table.number,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get title => $composableBuilder(
    column: $table.title,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get type => $composableBuilder(
    column: $table.type,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get priority => $composableBuilder(
    column: $table.priority,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get status => $composableBuilder(
    column: $table.status,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get equipmentCode => $composableBuilder(
    column: $table.equipmentCode,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get equipmentName => $composableBuilder(
    column: $table.equipmentName,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get equipmentCriticality => $composableBuilder(
    column: $table.equipmentCriticality,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get areaName => $composableBuilder(
    column: $table.areaName,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get plannedStart => $composableBuilder(
    column: $table.plannedStart,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get dueAt => $composableBuilder(
    column: $table.dueAt,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get estimatedMinutes => $composableBuilder(
    column: $table.estimatedMinutes,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get assigneesJson => $composableBuilder(
    column: $table.assigneesJson,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<bool> get lotoRequired => $composableBuilder(
    column: $table.lotoRequired,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<bool> get lotoCompleted => $composableBuilder(
    column: $table.lotoCompleted,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get downtimeStart => $composableBuilder(
    column: $table.downtimeStart,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get downtimeEnd => $composableBuilder(
    column: $table.downtimeEnd,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get description => $composableBuilder(
    column: $table.description,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get symptomCodeId => $composableBuilder(
    column: $table.symptomCodeId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get causeCodeId => $composableBuilder(
    column: $table.causeCodeId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get remedyCodeId => $composableBuilder(
    column: $table.remedyCodeId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get actionReport => $composableBuilder(
    column: $table.actionReport,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get machineRestartedAt => $composableBuilder(
    column: $table.machineRestartedAt,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get allowedTransitionsJson => $composableBuilder(
    column: $table.allowedTransitionsJson,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get preventivePlanName => $composableBuilder(
    column: $table.preventivePlanName,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get workRequestNumber => $composableBuilder(
    column: $table.workRequestNumber,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get tasksTotal => $composableBuilder(
    column: $table.tasksTotal,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get tasksDone => $composableBuilder(
    column: $table.tasksDone,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get serverVersion => $composableBuilder(
    column: $table.serverVersion,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get serverUpdatedAt => $composableBuilder(
    column: $table.serverUpdatedAt,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get removedAt => $composableBuilder(
    column: $table.removedAt,
    builder: (column) => ColumnFilters(column),
  );
}

class $$WorkOrdersTableOrderingComposer
    extends Composer<_$AppDatabase, $WorkOrdersTable> {
  $$WorkOrdersTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get number => $composableBuilder(
    column: $table.number,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get title => $composableBuilder(
    column: $table.title,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get type => $composableBuilder(
    column: $table.type,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get priority => $composableBuilder(
    column: $table.priority,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get status => $composableBuilder(
    column: $table.status,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get equipmentCode => $composableBuilder(
    column: $table.equipmentCode,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get equipmentName => $composableBuilder(
    column: $table.equipmentName,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get equipmentCriticality => $composableBuilder(
    column: $table.equipmentCriticality,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get areaName => $composableBuilder(
    column: $table.areaName,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get plannedStart => $composableBuilder(
    column: $table.plannedStart,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get dueAt => $composableBuilder(
    column: $table.dueAt,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get estimatedMinutes => $composableBuilder(
    column: $table.estimatedMinutes,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get assigneesJson => $composableBuilder(
    column: $table.assigneesJson,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<bool> get lotoRequired => $composableBuilder(
    column: $table.lotoRequired,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<bool> get lotoCompleted => $composableBuilder(
    column: $table.lotoCompleted,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get downtimeStart => $composableBuilder(
    column: $table.downtimeStart,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get downtimeEnd => $composableBuilder(
    column: $table.downtimeEnd,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get description => $composableBuilder(
    column: $table.description,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get symptomCodeId => $composableBuilder(
    column: $table.symptomCodeId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get causeCodeId => $composableBuilder(
    column: $table.causeCodeId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get remedyCodeId => $composableBuilder(
    column: $table.remedyCodeId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get actionReport => $composableBuilder(
    column: $table.actionReport,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get machineRestartedAt => $composableBuilder(
    column: $table.machineRestartedAt,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get allowedTransitionsJson => $composableBuilder(
    column: $table.allowedTransitionsJson,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get preventivePlanName => $composableBuilder(
    column: $table.preventivePlanName,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get workRequestNumber => $composableBuilder(
    column: $table.workRequestNumber,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get tasksTotal => $composableBuilder(
    column: $table.tasksTotal,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get tasksDone => $composableBuilder(
    column: $table.tasksDone,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get serverVersion => $composableBuilder(
    column: $table.serverVersion,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get serverUpdatedAt => $composableBuilder(
    column: $table.serverUpdatedAt,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get removedAt => $composableBuilder(
    column: $table.removedAt,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$WorkOrdersTableAnnotationComposer
    extends Composer<_$AppDatabase, $WorkOrdersTable> {
  $$WorkOrdersTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get number =>
      $composableBuilder(column: $table.number, builder: (column) => column);

  GeneratedColumn<String> get title =>
      $composableBuilder(column: $table.title, builder: (column) => column);

  GeneratedColumn<String> get type =>
      $composableBuilder(column: $table.type, builder: (column) => column);

  GeneratedColumn<String> get priority =>
      $composableBuilder(column: $table.priority, builder: (column) => column);

  GeneratedColumn<String> get status =>
      $composableBuilder(column: $table.status, builder: (column) => column);

  GeneratedColumn<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get equipmentCode => $composableBuilder(
    column: $table.equipmentCode,
    builder: (column) => column,
  );

  GeneratedColumn<String> get equipmentName => $composableBuilder(
    column: $table.equipmentName,
    builder: (column) => column,
  );

  GeneratedColumn<String> get equipmentCriticality => $composableBuilder(
    column: $table.equipmentCriticality,
    builder: (column) => column,
  );

  GeneratedColumn<String> get areaName =>
      $composableBuilder(column: $table.areaName, builder: (column) => column);

  GeneratedColumn<DateTime> get plannedStart => $composableBuilder(
    column: $table.plannedStart,
    builder: (column) => column,
  );

  GeneratedColumn<DateTime> get dueAt =>
      $composableBuilder(column: $table.dueAt, builder: (column) => column);

  GeneratedColumn<int> get estimatedMinutes => $composableBuilder(
    column: $table.estimatedMinutes,
    builder: (column) => column,
  );

  GeneratedColumn<String> get assigneesJson => $composableBuilder(
    column: $table.assigneesJson,
    builder: (column) => column,
  );

  GeneratedColumn<bool> get lotoRequired => $composableBuilder(
    column: $table.lotoRequired,
    builder: (column) => column,
  );

  GeneratedColumn<bool> get lotoCompleted => $composableBuilder(
    column: $table.lotoCompleted,
    builder: (column) => column,
  );

  GeneratedColumn<DateTime> get downtimeStart => $composableBuilder(
    column: $table.downtimeStart,
    builder: (column) => column,
  );

  GeneratedColumn<DateTime> get downtimeEnd => $composableBuilder(
    column: $table.downtimeEnd,
    builder: (column) => column,
  );

  GeneratedColumn<String> get description => $composableBuilder(
    column: $table.description,
    builder: (column) => column,
  );

  GeneratedColumn<String> get symptomCodeId => $composableBuilder(
    column: $table.symptomCodeId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get causeCodeId => $composableBuilder(
    column: $table.causeCodeId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get remedyCodeId => $composableBuilder(
    column: $table.remedyCodeId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get actionReport => $composableBuilder(
    column: $table.actionReport,
    builder: (column) => column,
  );

  GeneratedColumn<DateTime> get machineRestartedAt => $composableBuilder(
    column: $table.machineRestartedAt,
    builder: (column) => column,
  );

  GeneratedColumn<String> get allowedTransitionsJson => $composableBuilder(
    column: $table.allowedTransitionsJson,
    builder: (column) => column,
  );

  GeneratedColumn<String> get preventivePlanName => $composableBuilder(
    column: $table.preventivePlanName,
    builder: (column) => column,
  );

  GeneratedColumn<String> get workRequestNumber => $composableBuilder(
    column: $table.workRequestNumber,
    builder: (column) => column,
  );

  GeneratedColumn<int> get tasksTotal => $composableBuilder(
    column: $table.tasksTotal,
    builder: (column) => column,
  );

  GeneratedColumn<int> get tasksDone =>
      $composableBuilder(column: $table.tasksDone, builder: (column) => column);

  GeneratedColumn<int> get serverVersion => $composableBuilder(
    column: $table.serverVersion,
    builder: (column) => column,
  );

  GeneratedColumn<DateTime> get serverUpdatedAt => $composableBuilder(
    column: $table.serverUpdatedAt,
    builder: (column) => column,
  );

  GeneratedColumn<DateTime> get removedAt =>
      $composableBuilder(column: $table.removedAt, builder: (column) => column);
}

class $$WorkOrdersTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $WorkOrdersTable,
          WorkOrder,
          $$WorkOrdersTableFilterComposer,
          $$WorkOrdersTableOrderingComposer,
          $$WorkOrdersTableAnnotationComposer,
          $$WorkOrdersTableCreateCompanionBuilder,
          $$WorkOrdersTableUpdateCompanionBuilder,
          (
            WorkOrder,
            BaseReferences<_$AppDatabase, $WorkOrdersTable, WorkOrder>,
          ),
          WorkOrder,
          PrefetchHooks Function()
        > {
  $$WorkOrdersTableTableManager(_$AppDatabase db, $WorkOrdersTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$WorkOrdersTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$WorkOrdersTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$WorkOrdersTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> number = const Value.absent(),
                Value<String> title = const Value.absent(),
                Value<String> type = const Value.absent(),
                Value<String> priority = const Value.absent(),
                Value<String> status = const Value.absent(),
                Value<String> equipmentId = const Value.absent(),
                Value<String> equipmentCode = const Value.absent(),
                Value<String> equipmentName = const Value.absent(),
                Value<String?> equipmentCriticality = const Value.absent(),
                Value<String?> areaName = const Value.absent(),
                Value<DateTime?> plannedStart = const Value.absent(),
                Value<DateTime?> dueAt = const Value.absent(),
                Value<int?> estimatedMinutes = const Value.absent(),
                Value<String> assigneesJson = const Value.absent(),
                Value<bool> lotoRequired = const Value.absent(),
                Value<bool> lotoCompleted = const Value.absent(),
                Value<DateTime?> downtimeStart = const Value.absent(),
                Value<DateTime?> downtimeEnd = const Value.absent(),
                Value<String?> description = const Value.absent(),
                Value<String?> symptomCodeId = const Value.absent(),
                Value<String?> causeCodeId = const Value.absent(),
                Value<String?> remedyCodeId = const Value.absent(),
                Value<String?> actionReport = const Value.absent(),
                Value<DateTime?> machineRestartedAt = const Value.absent(),
                Value<String> allowedTransitionsJson = const Value.absent(),
                Value<String?> preventivePlanName = const Value.absent(),
                Value<String?> workRequestNumber = const Value.absent(),
                Value<int> tasksTotal = const Value.absent(),
                Value<int> tasksDone = const Value.absent(),
                Value<int?> serverVersion = const Value.absent(),
                Value<DateTime?> serverUpdatedAt = const Value.absent(),
                Value<DateTime?> removedAt = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => WorkOrdersCompanion(
                id: id,
                number: number,
                title: title,
                type: type,
                priority: priority,
                status: status,
                equipmentId: equipmentId,
                equipmentCode: equipmentCode,
                equipmentName: equipmentName,
                equipmentCriticality: equipmentCriticality,
                areaName: areaName,
                plannedStart: plannedStart,
                dueAt: dueAt,
                estimatedMinutes: estimatedMinutes,
                assigneesJson: assigneesJson,
                lotoRequired: lotoRequired,
                lotoCompleted: lotoCompleted,
                downtimeStart: downtimeStart,
                downtimeEnd: downtimeEnd,
                description: description,
                symptomCodeId: symptomCodeId,
                causeCodeId: causeCodeId,
                remedyCodeId: remedyCodeId,
                actionReport: actionReport,
                machineRestartedAt: machineRestartedAt,
                allowedTransitionsJson: allowedTransitionsJson,
                preventivePlanName: preventivePlanName,
                workRequestNumber: workRequestNumber,
                tasksTotal: tasksTotal,
                tasksDone: tasksDone,
                serverVersion: serverVersion,
                serverUpdatedAt: serverUpdatedAt,
                removedAt: removedAt,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String number,
                required String title,
                required String type,
                required String priority,
                required String status,
                required String equipmentId,
                required String equipmentCode,
                required String equipmentName,
                Value<String?> equipmentCriticality = const Value.absent(),
                Value<String?> areaName = const Value.absent(),
                Value<DateTime?> plannedStart = const Value.absent(),
                Value<DateTime?> dueAt = const Value.absent(),
                Value<int?> estimatedMinutes = const Value.absent(),
                Value<String> assigneesJson = const Value.absent(),
                Value<bool> lotoRequired = const Value.absent(),
                Value<bool> lotoCompleted = const Value.absent(),
                Value<DateTime?> downtimeStart = const Value.absent(),
                Value<DateTime?> downtimeEnd = const Value.absent(),
                Value<String?> description = const Value.absent(),
                Value<String?> symptomCodeId = const Value.absent(),
                Value<String?> causeCodeId = const Value.absent(),
                Value<String?> remedyCodeId = const Value.absent(),
                Value<String?> actionReport = const Value.absent(),
                Value<DateTime?> machineRestartedAt = const Value.absent(),
                Value<String> allowedTransitionsJson = const Value.absent(),
                Value<String?> preventivePlanName = const Value.absent(),
                Value<String?> workRequestNumber = const Value.absent(),
                Value<int> tasksTotal = const Value.absent(),
                Value<int> tasksDone = const Value.absent(),
                Value<int?> serverVersion = const Value.absent(),
                Value<DateTime?> serverUpdatedAt = const Value.absent(),
                Value<DateTime?> removedAt = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => WorkOrdersCompanion.insert(
                id: id,
                number: number,
                title: title,
                type: type,
                priority: priority,
                status: status,
                equipmentId: equipmentId,
                equipmentCode: equipmentCode,
                equipmentName: equipmentName,
                equipmentCriticality: equipmentCriticality,
                areaName: areaName,
                plannedStart: plannedStart,
                dueAt: dueAt,
                estimatedMinutes: estimatedMinutes,
                assigneesJson: assigneesJson,
                lotoRequired: lotoRequired,
                lotoCompleted: lotoCompleted,
                downtimeStart: downtimeStart,
                downtimeEnd: downtimeEnd,
                description: description,
                symptomCodeId: symptomCodeId,
                causeCodeId: causeCodeId,
                remedyCodeId: remedyCodeId,
                actionReport: actionReport,
                machineRestartedAt: machineRestartedAt,
                allowedTransitionsJson: allowedTransitionsJson,
                preventivePlanName: preventivePlanName,
                workRequestNumber: workRequestNumber,
                tasksTotal: tasksTotal,
                tasksDone: tasksDone,
                serverVersion: serverVersion,
                serverUpdatedAt: serverUpdatedAt,
                removedAt: removedAt,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$WorkOrdersTable, WorkOrder>(table),
                  BaseReferences<_$AppDatabase, $WorkOrdersTable, WorkOrder>(
                    db,
                    table,
                    e,
                  ),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$WorkOrdersTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $WorkOrdersTable,
      WorkOrder,
      $$WorkOrdersTableFilterComposer,
      $$WorkOrdersTableOrderingComposer,
      $$WorkOrdersTableAnnotationComposer,
      $$WorkOrdersTableCreateCompanionBuilder,
      $$WorkOrdersTableUpdateCompanionBuilder,
      (WorkOrder, BaseReferences<_$AppDatabase, $WorkOrdersTable, WorkOrder>),
      WorkOrder,
      PrefetchHooks Function()
    >;
typedef $$WorkOrderTasksTableCreateCompanionBuilder =
    WorkOrderTasksCompanion Function({
      required String id,
      required String workOrderId,
      required int position,
      required String type,
      required String label,
      Value<String?> unit,
      Value<double?> minValue,
      Value<double?> maxValue,
      Value<double?> measuredValue,
      Value<bool> done,
      Value<bool> outOfRange,
      Value<String?> comment,
      Value<String?> photoAttachmentId,
      Value<int?> serverVersion,
      Value<int> rowid,
    });
typedef $$WorkOrderTasksTableUpdateCompanionBuilder =
    WorkOrderTasksCompanion Function({
      Value<String> id,
      Value<String> workOrderId,
      Value<int> position,
      Value<String> type,
      Value<String> label,
      Value<String?> unit,
      Value<double?> minValue,
      Value<double?> maxValue,
      Value<double?> measuredValue,
      Value<bool> done,
      Value<bool> outOfRange,
      Value<String?> comment,
      Value<String?> photoAttachmentId,
      Value<int?> serverVersion,
      Value<int> rowid,
    });

class $$WorkOrderTasksTableFilterComposer
    extends Composer<_$AppDatabase, $WorkOrderTasksTable> {
  $$WorkOrderTasksTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get position => $composableBuilder(
    column: $table.position,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get type => $composableBuilder(
    column: $table.type,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get label => $composableBuilder(
    column: $table.label,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get unit => $composableBuilder(
    column: $table.unit,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<double> get minValue => $composableBuilder(
    column: $table.minValue,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<double> get maxValue => $composableBuilder(
    column: $table.maxValue,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<double> get measuredValue => $composableBuilder(
    column: $table.measuredValue,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<bool> get done => $composableBuilder(
    column: $table.done,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<bool> get outOfRange => $composableBuilder(
    column: $table.outOfRange,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get comment => $composableBuilder(
    column: $table.comment,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get photoAttachmentId => $composableBuilder(
    column: $table.photoAttachmentId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get serverVersion => $composableBuilder(
    column: $table.serverVersion,
    builder: (column) => ColumnFilters(column),
  );
}

class $$WorkOrderTasksTableOrderingComposer
    extends Composer<_$AppDatabase, $WorkOrderTasksTable> {
  $$WorkOrderTasksTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get position => $composableBuilder(
    column: $table.position,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get type => $composableBuilder(
    column: $table.type,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get label => $composableBuilder(
    column: $table.label,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get unit => $composableBuilder(
    column: $table.unit,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<double> get minValue => $composableBuilder(
    column: $table.minValue,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<double> get maxValue => $composableBuilder(
    column: $table.maxValue,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<double> get measuredValue => $composableBuilder(
    column: $table.measuredValue,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<bool> get done => $composableBuilder(
    column: $table.done,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<bool> get outOfRange => $composableBuilder(
    column: $table.outOfRange,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get comment => $composableBuilder(
    column: $table.comment,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get photoAttachmentId => $composableBuilder(
    column: $table.photoAttachmentId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get serverVersion => $composableBuilder(
    column: $table.serverVersion,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$WorkOrderTasksTableAnnotationComposer
    extends Composer<_$AppDatabase, $WorkOrderTasksTable> {
  $$WorkOrderTasksTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => column,
  );

  GeneratedColumn<int> get position =>
      $composableBuilder(column: $table.position, builder: (column) => column);

  GeneratedColumn<String> get type =>
      $composableBuilder(column: $table.type, builder: (column) => column);

  GeneratedColumn<String> get label =>
      $composableBuilder(column: $table.label, builder: (column) => column);

  GeneratedColumn<String> get unit =>
      $composableBuilder(column: $table.unit, builder: (column) => column);

  GeneratedColumn<double> get minValue =>
      $composableBuilder(column: $table.minValue, builder: (column) => column);

  GeneratedColumn<double> get maxValue =>
      $composableBuilder(column: $table.maxValue, builder: (column) => column);

  GeneratedColumn<double> get measuredValue => $composableBuilder(
    column: $table.measuredValue,
    builder: (column) => column,
  );

  GeneratedColumn<bool> get done =>
      $composableBuilder(column: $table.done, builder: (column) => column);

  GeneratedColumn<bool> get outOfRange => $composableBuilder(
    column: $table.outOfRange,
    builder: (column) => column,
  );

  GeneratedColumn<String> get comment =>
      $composableBuilder(column: $table.comment, builder: (column) => column);

  GeneratedColumn<String> get photoAttachmentId => $composableBuilder(
    column: $table.photoAttachmentId,
    builder: (column) => column,
  );

  GeneratedColumn<int> get serverVersion => $composableBuilder(
    column: $table.serverVersion,
    builder: (column) => column,
  );
}

class $$WorkOrderTasksTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $WorkOrderTasksTable,
          WorkOrderTask,
          $$WorkOrderTasksTableFilterComposer,
          $$WorkOrderTasksTableOrderingComposer,
          $$WorkOrderTasksTableAnnotationComposer,
          $$WorkOrderTasksTableCreateCompanionBuilder,
          $$WorkOrderTasksTableUpdateCompanionBuilder,
          (
            WorkOrderTask,
            BaseReferences<_$AppDatabase, $WorkOrderTasksTable, WorkOrderTask>,
          ),
          WorkOrderTask,
          PrefetchHooks Function()
        > {
  $$WorkOrderTasksTableTableManager(
    _$AppDatabase db,
    $WorkOrderTasksTable table,
  ) : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$WorkOrderTasksTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$WorkOrderTasksTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$WorkOrderTasksTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> workOrderId = const Value.absent(),
                Value<int> position = const Value.absent(),
                Value<String> type = const Value.absent(),
                Value<String> label = const Value.absent(),
                Value<String?> unit = const Value.absent(),
                Value<double?> minValue = const Value.absent(),
                Value<double?> maxValue = const Value.absent(),
                Value<double?> measuredValue = const Value.absent(),
                Value<bool> done = const Value.absent(),
                Value<bool> outOfRange = const Value.absent(),
                Value<String?> comment = const Value.absent(),
                Value<String?> photoAttachmentId = const Value.absent(),
                Value<int?> serverVersion = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => WorkOrderTasksCompanion(
                id: id,
                workOrderId: workOrderId,
                position: position,
                type: type,
                label: label,
                unit: unit,
                minValue: minValue,
                maxValue: maxValue,
                measuredValue: measuredValue,
                done: done,
                outOfRange: outOfRange,
                comment: comment,
                photoAttachmentId: photoAttachmentId,
                serverVersion: serverVersion,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String workOrderId,
                required int position,
                required String type,
                required String label,
                Value<String?> unit = const Value.absent(),
                Value<double?> minValue = const Value.absent(),
                Value<double?> maxValue = const Value.absent(),
                Value<double?> measuredValue = const Value.absent(),
                Value<bool> done = const Value.absent(),
                Value<bool> outOfRange = const Value.absent(),
                Value<String?> comment = const Value.absent(),
                Value<String?> photoAttachmentId = const Value.absent(),
                Value<int?> serverVersion = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => WorkOrderTasksCompanion.insert(
                id: id,
                workOrderId: workOrderId,
                position: position,
                type: type,
                label: label,
                unit: unit,
                minValue: minValue,
                maxValue: maxValue,
                measuredValue: measuredValue,
                done: done,
                outOfRange: outOfRange,
                comment: comment,
                photoAttachmentId: photoAttachmentId,
                serverVersion: serverVersion,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$WorkOrderTasksTable, WorkOrderTask>(table),
                  BaseReferences<
                    _$AppDatabase,
                    $WorkOrderTasksTable,
                    WorkOrderTask
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$WorkOrderTasksTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $WorkOrderTasksTable,
      WorkOrderTask,
      $$WorkOrderTasksTableFilterComposer,
      $$WorkOrderTasksTableOrderingComposer,
      $$WorkOrderTasksTableAnnotationComposer,
      $$WorkOrderTasksTableCreateCompanionBuilder,
      $$WorkOrderTasksTableUpdateCompanionBuilder,
      (
        WorkOrderTask,
        BaseReferences<_$AppDatabase, $WorkOrderTasksTable, WorkOrderTask>,
      ),
      WorkOrderTask,
      PrefetchHooks Function()
    >;
typedef $$LockoutStepsTableCreateCompanionBuilder =
    LockoutStepsCompanion Function({
      required String id,
      required String workOrderId,
      required int position,
      required String labelFr,
      Value<String?> labelAr,
      Value<bool> checked,
      Value<DateTime?> checkedAt,
      Value<int> rowid,
    });
typedef $$LockoutStepsTableUpdateCompanionBuilder =
    LockoutStepsCompanion Function({
      Value<String> id,
      Value<String> workOrderId,
      Value<int> position,
      Value<String> labelFr,
      Value<String?> labelAr,
      Value<bool> checked,
      Value<DateTime?> checkedAt,
      Value<int> rowid,
    });

class $$LockoutStepsTableFilterComposer
    extends Composer<_$AppDatabase, $LockoutStepsTable> {
  $$LockoutStepsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get position => $composableBuilder(
    column: $table.position,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get labelFr => $composableBuilder(
    column: $table.labelFr,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get labelAr => $composableBuilder(
    column: $table.labelAr,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<bool> get checked => $composableBuilder(
    column: $table.checked,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get checkedAt => $composableBuilder(
    column: $table.checkedAt,
    builder: (column) => ColumnFilters(column),
  );
}

class $$LockoutStepsTableOrderingComposer
    extends Composer<_$AppDatabase, $LockoutStepsTable> {
  $$LockoutStepsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get position => $composableBuilder(
    column: $table.position,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get labelFr => $composableBuilder(
    column: $table.labelFr,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get labelAr => $composableBuilder(
    column: $table.labelAr,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<bool> get checked => $composableBuilder(
    column: $table.checked,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get checkedAt => $composableBuilder(
    column: $table.checkedAt,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$LockoutStepsTableAnnotationComposer
    extends Composer<_$AppDatabase, $LockoutStepsTable> {
  $$LockoutStepsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => column,
  );

  GeneratedColumn<int> get position =>
      $composableBuilder(column: $table.position, builder: (column) => column);

  GeneratedColumn<String> get labelFr =>
      $composableBuilder(column: $table.labelFr, builder: (column) => column);

  GeneratedColumn<String> get labelAr =>
      $composableBuilder(column: $table.labelAr, builder: (column) => column);

  GeneratedColumn<bool> get checked =>
      $composableBuilder(column: $table.checked, builder: (column) => column);

  GeneratedColumn<DateTime> get checkedAt =>
      $composableBuilder(column: $table.checkedAt, builder: (column) => column);
}

class $$LockoutStepsTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $LockoutStepsTable,
          LockoutStep,
          $$LockoutStepsTableFilterComposer,
          $$LockoutStepsTableOrderingComposer,
          $$LockoutStepsTableAnnotationComposer,
          $$LockoutStepsTableCreateCompanionBuilder,
          $$LockoutStepsTableUpdateCompanionBuilder,
          (
            LockoutStep,
            BaseReferences<_$AppDatabase, $LockoutStepsTable, LockoutStep>,
          ),
          LockoutStep,
          PrefetchHooks Function()
        > {
  $$LockoutStepsTableTableManager(_$AppDatabase db, $LockoutStepsTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$LockoutStepsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$LockoutStepsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$LockoutStepsTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> workOrderId = const Value.absent(),
                Value<int> position = const Value.absent(),
                Value<String> labelFr = const Value.absent(),
                Value<String?> labelAr = const Value.absent(),
                Value<bool> checked = const Value.absent(),
                Value<DateTime?> checkedAt = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => LockoutStepsCompanion(
                id: id,
                workOrderId: workOrderId,
                position: position,
                labelFr: labelFr,
                labelAr: labelAr,
                checked: checked,
                checkedAt: checkedAt,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String workOrderId,
                required int position,
                required String labelFr,
                Value<String?> labelAr = const Value.absent(),
                Value<bool> checked = const Value.absent(),
                Value<DateTime?> checkedAt = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => LockoutStepsCompanion.insert(
                id: id,
                workOrderId: workOrderId,
                position: position,
                labelFr: labelFr,
                labelAr: labelAr,
                checked: checked,
                checkedAt: checkedAt,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$LockoutStepsTable, LockoutStep>(table),
                  BaseReferences<
                    _$AppDatabase,
                    $LockoutStepsTable,
                    LockoutStep
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$LockoutStepsTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $LockoutStepsTable,
      LockoutStep,
      $$LockoutStepsTableFilterComposer,
      $$LockoutStepsTableOrderingComposer,
      $$LockoutStepsTableAnnotationComposer,
      $$LockoutStepsTableCreateCompanionBuilder,
      $$LockoutStepsTableUpdateCompanionBuilder,
      (
        LockoutStep,
        BaseReferences<_$AppDatabase, $LockoutStepsTable, LockoutStep>,
      ),
      LockoutStep,
      PrefetchHooks Function()
    >;
typedef $$LaborEntriesTableCreateCompanionBuilder =
    LaborEntriesCompanion Function({
      required String id,
      required String workOrderId,
      Value<String?> technicianId,
      Value<String?> technicianName,
      required DateTime startedAt,
      Value<DateTime?> finishedAt,
      Value<String?> notes,
      Value<bool> pending,
      Value<int> rowid,
    });
typedef $$LaborEntriesTableUpdateCompanionBuilder =
    LaborEntriesCompanion Function({
      Value<String> id,
      Value<String> workOrderId,
      Value<String?> technicianId,
      Value<String?> technicianName,
      Value<DateTime> startedAt,
      Value<DateTime?> finishedAt,
      Value<String?> notes,
      Value<bool> pending,
      Value<int> rowid,
    });

class $$LaborEntriesTableFilterComposer
    extends Composer<_$AppDatabase, $LaborEntriesTable> {
  $$LaborEntriesTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get technicianId => $composableBuilder(
    column: $table.technicianId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get technicianName => $composableBuilder(
    column: $table.technicianName,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get startedAt => $composableBuilder(
    column: $table.startedAt,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get finishedAt => $composableBuilder(
    column: $table.finishedAt,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get notes => $composableBuilder(
    column: $table.notes,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<bool> get pending => $composableBuilder(
    column: $table.pending,
    builder: (column) => ColumnFilters(column),
  );
}

class $$LaborEntriesTableOrderingComposer
    extends Composer<_$AppDatabase, $LaborEntriesTable> {
  $$LaborEntriesTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get technicianId => $composableBuilder(
    column: $table.technicianId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get technicianName => $composableBuilder(
    column: $table.technicianName,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get startedAt => $composableBuilder(
    column: $table.startedAt,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get finishedAt => $composableBuilder(
    column: $table.finishedAt,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get notes => $composableBuilder(
    column: $table.notes,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<bool> get pending => $composableBuilder(
    column: $table.pending,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$LaborEntriesTableAnnotationComposer
    extends Composer<_$AppDatabase, $LaborEntriesTable> {
  $$LaborEntriesTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get technicianId => $composableBuilder(
    column: $table.technicianId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get technicianName => $composableBuilder(
    column: $table.technicianName,
    builder: (column) => column,
  );

  GeneratedColumn<DateTime> get startedAt =>
      $composableBuilder(column: $table.startedAt, builder: (column) => column);

  GeneratedColumn<DateTime> get finishedAt => $composableBuilder(
    column: $table.finishedAt,
    builder: (column) => column,
  );

  GeneratedColumn<String> get notes =>
      $composableBuilder(column: $table.notes, builder: (column) => column);

  GeneratedColumn<bool> get pending =>
      $composableBuilder(column: $table.pending, builder: (column) => column);
}

class $$LaborEntriesTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $LaborEntriesTable,
          LaborEntry,
          $$LaborEntriesTableFilterComposer,
          $$LaborEntriesTableOrderingComposer,
          $$LaborEntriesTableAnnotationComposer,
          $$LaborEntriesTableCreateCompanionBuilder,
          $$LaborEntriesTableUpdateCompanionBuilder,
          (
            LaborEntry,
            BaseReferences<_$AppDatabase, $LaborEntriesTable, LaborEntry>,
          ),
          LaborEntry,
          PrefetchHooks Function()
        > {
  $$LaborEntriesTableTableManager(_$AppDatabase db, $LaborEntriesTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$LaborEntriesTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$LaborEntriesTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$LaborEntriesTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> workOrderId = const Value.absent(),
                Value<String?> technicianId = const Value.absent(),
                Value<String?> technicianName = const Value.absent(),
                Value<DateTime> startedAt = const Value.absent(),
                Value<DateTime?> finishedAt = const Value.absent(),
                Value<String?> notes = const Value.absent(),
                Value<bool> pending = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => LaborEntriesCompanion(
                id: id,
                workOrderId: workOrderId,
                technicianId: technicianId,
                technicianName: technicianName,
                startedAt: startedAt,
                finishedAt: finishedAt,
                notes: notes,
                pending: pending,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String workOrderId,
                Value<String?> technicianId = const Value.absent(),
                Value<String?> technicianName = const Value.absent(),
                required DateTime startedAt,
                Value<DateTime?> finishedAt = const Value.absent(),
                Value<String?> notes = const Value.absent(),
                Value<bool> pending = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => LaborEntriesCompanion.insert(
                id: id,
                workOrderId: workOrderId,
                technicianId: technicianId,
                technicianName: technicianName,
                startedAt: startedAt,
                finishedAt: finishedAt,
                notes: notes,
                pending: pending,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$LaborEntriesTable, LaborEntry>(table),
                  BaseReferences<_$AppDatabase, $LaborEntriesTable, LaborEntry>(
                    db,
                    table,
                    e,
                  ),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$LaborEntriesTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $LaborEntriesTable,
      LaborEntry,
      $$LaborEntriesTableFilterComposer,
      $$LaborEntriesTableOrderingComposer,
      $$LaborEntriesTableAnnotationComposer,
      $$LaborEntriesTableCreateCompanionBuilder,
      $$LaborEntriesTableUpdateCompanionBuilder,
      (
        LaborEntry,
        BaseReferences<_$AppDatabase, $LaborEntriesTable, LaborEntry>,
      ),
      LaborEntry,
      PrefetchHooks Function()
    >;
typedef $$AttachmentsTableCreateCompanionBuilder =
    AttachmentsCompanion Function({
      required String id,
      Value<String?> workOrderId,
      Value<String?> workRequestId,
      Value<String?> taskId,
      required String kind,
      Value<String?> fileName,
      Value<String?> localPath,
      Value<int?> sizeBytes,
      Value<bool> uploaded,
      required DateTime createdAt,
      Value<int> rowid,
    });
typedef $$AttachmentsTableUpdateCompanionBuilder =
    AttachmentsCompanion Function({
      Value<String> id,
      Value<String?> workOrderId,
      Value<String?> workRequestId,
      Value<String?> taskId,
      Value<String> kind,
      Value<String?> fileName,
      Value<String?> localPath,
      Value<int?> sizeBytes,
      Value<bool> uploaded,
      Value<DateTime> createdAt,
      Value<int> rowid,
    });

class $$AttachmentsTableFilterComposer
    extends Composer<_$AppDatabase, $AttachmentsTable> {
  $$AttachmentsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get workRequestId => $composableBuilder(
    column: $table.workRequestId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get taskId => $composableBuilder(
    column: $table.taskId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get kind => $composableBuilder(
    column: $table.kind,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get fileName => $composableBuilder(
    column: $table.fileName,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get localPath => $composableBuilder(
    column: $table.localPath,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get sizeBytes => $composableBuilder(
    column: $table.sizeBytes,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<bool> get uploaded => $composableBuilder(
    column: $table.uploaded,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get createdAt => $composableBuilder(
    column: $table.createdAt,
    builder: (column) => ColumnFilters(column),
  );
}

class $$AttachmentsTableOrderingComposer
    extends Composer<_$AppDatabase, $AttachmentsTable> {
  $$AttachmentsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get workRequestId => $composableBuilder(
    column: $table.workRequestId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get taskId => $composableBuilder(
    column: $table.taskId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get kind => $composableBuilder(
    column: $table.kind,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get fileName => $composableBuilder(
    column: $table.fileName,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get localPath => $composableBuilder(
    column: $table.localPath,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get sizeBytes => $composableBuilder(
    column: $table.sizeBytes,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<bool> get uploaded => $composableBuilder(
    column: $table.uploaded,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get createdAt => $composableBuilder(
    column: $table.createdAt,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$AttachmentsTableAnnotationComposer
    extends Composer<_$AppDatabase, $AttachmentsTable> {
  $$AttachmentsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get workRequestId => $composableBuilder(
    column: $table.workRequestId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get taskId =>
      $composableBuilder(column: $table.taskId, builder: (column) => column);

  GeneratedColumn<String> get kind =>
      $composableBuilder(column: $table.kind, builder: (column) => column);

  GeneratedColumn<String> get fileName =>
      $composableBuilder(column: $table.fileName, builder: (column) => column);

  GeneratedColumn<String> get localPath =>
      $composableBuilder(column: $table.localPath, builder: (column) => column);

  GeneratedColumn<int> get sizeBytes =>
      $composableBuilder(column: $table.sizeBytes, builder: (column) => column);

  GeneratedColumn<bool> get uploaded =>
      $composableBuilder(column: $table.uploaded, builder: (column) => column);

  GeneratedColumn<DateTime> get createdAt =>
      $composableBuilder(column: $table.createdAt, builder: (column) => column);
}

class $$AttachmentsTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $AttachmentsTable,
          Attachment,
          $$AttachmentsTableFilterComposer,
          $$AttachmentsTableOrderingComposer,
          $$AttachmentsTableAnnotationComposer,
          $$AttachmentsTableCreateCompanionBuilder,
          $$AttachmentsTableUpdateCompanionBuilder,
          (
            Attachment,
            BaseReferences<_$AppDatabase, $AttachmentsTable, Attachment>,
          ),
          Attachment,
          PrefetchHooks Function()
        > {
  $$AttachmentsTableTableManager(_$AppDatabase db, $AttachmentsTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$AttachmentsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$AttachmentsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$AttachmentsTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String?> workOrderId = const Value.absent(),
                Value<String?> workRequestId = const Value.absent(),
                Value<String?> taskId = const Value.absent(),
                Value<String> kind = const Value.absent(),
                Value<String?> fileName = const Value.absent(),
                Value<String?> localPath = const Value.absent(),
                Value<int?> sizeBytes = const Value.absent(),
                Value<bool> uploaded = const Value.absent(),
                Value<DateTime> createdAt = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => AttachmentsCompanion(
                id: id,
                workOrderId: workOrderId,
                workRequestId: workRequestId,
                taskId: taskId,
                kind: kind,
                fileName: fileName,
                localPath: localPath,
                sizeBytes: sizeBytes,
                uploaded: uploaded,
                createdAt: createdAt,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                Value<String?> workOrderId = const Value.absent(),
                Value<String?> workRequestId = const Value.absent(),
                Value<String?> taskId = const Value.absent(),
                required String kind,
                Value<String?> fileName = const Value.absent(),
                Value<String?> localPath = const Value.absent(),
                Value<int?> sizeBytes = const Value.absent(),
                Value<bool> uploaded = const Value.absent(),
                required DateTime createdAt,
                Value<int> rowid = const Value.absent(),
              }) => AttachmentsCompanion.insert(
                id: id,
                workOrderId: workOrderId,
                workRequestId: workRequestId,
                taskId: taskId,
                kind: kind,
                fileName: fileName,
                localPath: localPath,
                sizeBytes: sizeBytes,
                uploaded: uploaded,
                createdAt: createdAt,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$AttachmentsTable, Attachment>(table),
                  BaseReferences<_$AppDatabase, $AttachmentsTable, Attachment>(
                    db,
                    table,
                    e,
                  ),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$AttachmentsTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $AttachmentsTable,
      Attachment,
      $$AttachmentsTableFilterComposer,
      $$AttachmentsTableOrderingComposer,
      $$AttachmentsTableAnnotationComposer,
      $$AttachmentsTableCreateCompanionBuilder,
      $$AttachmentsTableUpdateCompanionBuilder,
      (
        Attachment,
        BaseReferences<_$AppDatabase, $AttachmentsTable, Attachment>,
      ),
      Attachment,
      PrefetchHooks Function()
    >;
typedef $$FailureCodesTableCreateCompanionBuilder =
    FailureCodesCompanion Function({
      required String id,
      required String type,
      required String code,
      required String labelFr,
      Value<String?> labelAr,
      Value<String?> equipmentFamily,
      Value<int> rowid,
    });
typedef $$FailureCodesTableUpdateCompanionBuilder =
    FailureCodesCompanion Function({
      Value<String> id,
      Value<String> type,
      Value<String> code,
      Value<String> labelFr,
      Value<String?> labelAr,
      Value<String?> equipmentFamily,
      Value<int> rowid,
    });

class $$FailureCodesTableFilterComposer
    extends Composer<_$AppDatabase, $FailureCodesTable> {
  $$FailureCodesTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get type => $composableBuilder(
    column: $table.type,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get code => $composableBuilder(
    column: $table.code,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get labelFr => $composableBuilder(
    column: $table.labelFr,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get labelAr => $composableBuilder(
    column: $table.labelAr,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get equipmentFamily => $composableBuilder(
    column: $table.equipmentFamily,
    builder: (column) => ColumnFilters(column),
  );
}

class $$FailureCodesTableOrderingComposer
    extends Composer<_$AppDatabase, $FailureCodesTable> {
  $$FailureCodesTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get type => $composableBuilder(
    column: $table.type,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get code => $composableBuilder(
    column: $table.code,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get labelFr => $composableBuilder(
    column: $table.labelFr,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get labelAr => $composableBuilder(
    column: $table.labelAr,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get equipmentFamily => $composableBuilder(
    column: $table.equipmentFamily,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$FailureCodesTableAnnotationComposer
    extends Composer<_$AppDatabase, $FailureCodesTable> {
  $$FailureCodesTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get type =>
      $composableBuilder(column: $table.type, builder: (column) => column);

  GeneratedColumn<String> get code =>
      $composableBuilder(column: $table.code, builder: (column) => column);

  GeneratedColumn<String> get labelFr =>
      $composableBuilder(column: $table.labelFr, builder: (column) => column);

  GeneratedColumn<String> get labelAr =>
      $composableBuilder(column: $table.labelAr, builder: (column) => column);

  GeneratedColumn<String> get equipmentFamily => $composableBuilder(
    column: $table.equipmentFamily,
    builder: (column) => column,
  );
}

class $$FailureCodesTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $FailureCodesTable,
          FailureCode,
          $$FailureCodesTableFilterComposer,
          $$FailureCodesTableOrderingComposer,
          $$FailureCodesTableAnnotationComposer,
          $$FailureCodesTableCreateCompanionBuilder,
          $$FailureCodesTableUpdateCompanionBuilder,
          (
            FailureCode,
            BaseReferences<_$AppDatabase, $FailureCodesTable, FailureCode>,
          ),
          FailureCode,
          PrefetchHooks Function()
        > {
  $$FailureCodesTableTableManager(_$AppDatabase db, $FailureCodesTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$FailureCodesTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$FailureCodesTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$FailureCodesTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> type = const Value.absent(),
                Value<String> code = const Value.absent(),
                Value<String> labelFr = const Value.absent(),
                Value<String?> labelAr = const Value.absent(),
                Value<String?> equipmentFamily = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => FailureCodesCompanion(
                id: id,
                type: type,
                code: code,
                labelFr: labelFr,
                labelAr: labelAr,
                equipmentFamily: equipmentFamily,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String type,
                required String code,
                required String labelFr,
                Value<String?> labelAr = const Value.absent(),
                Value<String?> equipmentFamily = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => FailureCodesCompanion.insert(
                id: id,
                type: type,
                code: code,
                labelFr: labelFr,
                labelAr: labelAr,
                equipmentFamily: equipmentFamily,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$FailureCodesTable, FailureCode>(table),
                  BaseReferences<
                    _$AppDatabase,
                    $FailureCodesTable,
                    FailureCode
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$FailureCodesTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $FailureCodesTable,
      FailureCode,
      $$FailureCodesTableFilterComposer,
      $$FailureCodesTableOrderingComposer,
      $$FailureCodesTableAnnotationComposer,
      $$FailureCodesTableCreateCompanionBuilder,
      $$FailureCodesTableUpdateCompanionBuilder,
      (
        FailureCode,
        BaseReferences<_$AppDatabase, $FailureCodesTable, FailureCode>,
      ),
      FailureCode,
      PrefetchHooks Function()
    >;
typedef $$PartsTableCreateCompanionBuilder = PartsCompanion Function({
  required String id,
  required String reference,
  required String name,
  required String unit,
  Value<double?> quantityAvailable,
  Value<bool> belowMinimum,
  Value<int> rowid,
});
typedef $$PartsTableUpdateCompanionBuilder = PartsCompanion Function({
  Value<String> id,
  Value<String> reference,
  Value<String> name,
  Value<String> unit,
  Value<double?> quantityAvailable,
  Value<bool> belowMinimum,
  Value<int> rowid,
});

class $$PartsTableFilterComposer extends Composer<_$AppDatabase, $PartsTable> {
  $$PartsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get reference => $composableBuilder(
    column: $table.reference,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get name => $composableBuilder(
    column: $table.name,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get unit => $composableBuilder(
    column: $table.unit,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<double> get quantityAvailable => $composableBuilder(
    column: $table.quantityAvailable,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<bool> get belowMinimum => $composableBuilder(
    column: $table.belowMinimum,
    builder: (column) => ColumnFilters(column),
  );
}

class $$PartsTableOrderingComposer
    extends Composer<_$AppDatabase, $PartsTable> {
  $$PartsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get reference => $composableBuilder(
    column: $table.reference,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get name => $composableBuilder(
    column: $table.name,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get unit => $composableBuilder(
    column: $table.unit,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<double> get quantityAvailable => $composableBuilder(
    column: $table.quantityAvailable,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<bool> get belowMinimum => $composableBuilder(
    column: $table.belowMinimum,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$PartsTableAnnotationComposer
    extends Composer<_$AppDatabase, $PartsTable> {
  $$PartsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get reference =>
      $composableBuilder(column: $table.reference, builder: (column) => column);

  GeneratedColumn<String> get name =>
      $composableBuilder(column: $table.name, builder: (column) => column);

  GeneratedColumn<String> get unit =>
      $composableBuilder(column: $table.unit, builder: (column) => column);

  GeneratedColumn<double> get quantityAvailable => $composableBuilder(
    column: $table.quantityAvailable,
    builder: (column) => column,
  );

  GeneratedColumn<bool> get belowMinimum => $composableBuilder(
    column: $table.belowMinimum,
    builder: (column) => column,
  );
}

class $$PartsTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $PartsTable,
          Part,
          $$PartsTableFilterComposer,
          $$PartsTableOrderingComposer,
          $$PartsTableAnnotationComposer,
          $$PartsTableCreateCompanionBuilder,
          $$PartsTableUpdateCompanionBuilder,
          (Part, BaseReferences<_$AppDatabase, $PartsTable, Part>),
          Part,
          PrefetchHooks Function()
        > {
  $$PartsTableTableManager(_$AppDatabase db, $PartsTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$PartsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$PartsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$PartsTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> reference = const Value.absent(),
                Value<String> name = const Value.absent(),
                Value<String> unit = const Value.absent(),
                Value<double?> quantityAvailable = const Value.absent(),
                Value<bool> belowMinimum = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => PartsCompanion(
                id: id,
                reference: reference,
                name: name,
                unit: unit,
                quantityAvailable: quantityAvailable,
                belowMinimum: belowMinimum,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String reference,
                required String name,
                required String unit,
                Value<double?> quantityAvailable = const Value.absent(),
                Value<bool> belowMinimum = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => PartsCompanion.insert(
                id: id,
                reference: reference,
                name: name,
                unit: unit,
                quantityAvailable: quantityAvailable,
                belowMinimum: belowMinimum,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$PartsTable, Part>(table),
                  BaseReferences<_$AppDatabase, $PartsTable, Part>(
                    db,
                    table,
                    e,
                  ),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$PartsTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $PartsTable,
      Part,
      $$PartsTableFilterComposer,
      $$PartsTableOrderingComposer,
      $$PartsTableAnnotationComposer,
      $$PartsTableCreateCompanionBuilder,
      $$PartsTableUpdateCompanionBuilder,
      (Part, BaseReferences<_$AppDatabase, $PartsTable, Part>),
      Part,
      PrefetchHooks Function()
    >;
typedef $$EquipmentPartsTableCreateCompanionBuilder =
    EquipmentPartsCompanion Function({
      required String equipmentId,
      required String partId,
      Value<int> rowid,
    });
typedef $$EquipmentPartsTableUpdateCompanionBuilder =
    EquipmentPartsCompanion Function({
      Value<String> equipmentId,
      Value<String> partId,
      Value<int> rowid,
    });

class $$EquipmentPartsTableFilterComposer
    extends Composer<_$AppDatabase, $EquipmentPartsTable> {
  $$EquipmentPartsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get partId => $composableBuilder(
    column: $table.partId,
    builder: (column) => ColumnFilters(column),
  );
}

class $$EquipmentPartsTableOrderingComposer
    extends Composer<_$AppDatabase, $EquipmentPartsTable> {
  $$EquipmentPartsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get partId => $composableBuilder(
    column: $table.partId,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$EquipmentPartsTableAnnotationComposer
    extends Composer<_$AppDatabase, $EquipmentPartsTable> {
  $$EquipmentPartsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get partId =>
      $composableBuilder(column: $table.partId, builder: (column) => column);
}

class $$EquipmentPartsTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $EquipmentPartsTable,
          EquipmentPart,
          $$EquipmentPartsTableFilterComposer,
          $$EquipmentPartsTableOrderingComposer,
          $$EquipmentPartsTableAnnotationComposer,
          $$EquipmentPartsTableCreateCompanionBuilder,
          $$EquipmentPartsTableUpdateCompanionBuilder,
          (
            EquipmentPart,
            BaseReferences<_$AppDatabase, $EquipmentPartsTable, EquipmentPart>,
          ),
          EquipmentPart,
          PrefetchHooks Function()
        > {
  $$EquipmentPartsTableTableManager(
    _$AppDatabase db,
    $EquipmentPartsTable table,
  ) : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$EquipmentPartsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$EquipmentPartsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$EquipmentPartsTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> equipmentId = const Value.absent(),
                Value<String> partId = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => EquipmentPartsCompanion(
                equipmentId: equipmentId,
                partId: partId,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String equipmentId,
                required String partId,
                Value<int> rowid = const Value.absent(),
              }) => EquipmentPartsCompanion.insert(
                equipmentId: equipmentId,
                partId: partId,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$EquipmentPartsTable, EquipmentPart>(table),
                  BaseReferences<
                    _$AppDatabase,
                    $EquipmentPartsTable,
                    EquipmentPart
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$EquipmentPartsTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $EquipmentPartsTable,
      EquipmentPart,
      $$EquipmentPartsTableFilterComposer,
      $$EquipmentPartsTableOrderingComposer,
      $$EquipmentPartsTableAnnotationComposer,
      $$EquipmentPartsTableCreateCompanionBuilder,
      $$EquipmentPartsTableUpdateCompanionBuilder,
      (
        EquipmentPart,
        BaseReferences<_$AppDatabase, $EquipmentPartsTable, EquipmentPart>,
      ),
      EquipmentPart,
      PrefetchHooks Function()
    >;
typedef $$WorkOrderPartLinesTableCreateCompanionBuilder =
    WorkOrderPartLinesCompanion Function({
      required String workOrderId,
      required String partId,
      Value<double> quantityReserved,
      Value<double> quantityIssued,
      Value<int> rowid,
    });
typedef $$WorkOrderPartLinesTableUpdateCompanionBuilder =
    WorkOrderPartLinesCompanion Function({
      Value<String> workOrderId,
      Value<String> partId,
      Value<double> quantityReserved,
      Value<double> quantityIssued,
      Value<int> rowid,
    });

class $$WorkOrderPartLinesTableFilterComposer
    extends Composer<_$AppDatabase, $WorkOrderPartLinesTable> {
  $$WorkOrderPartLinesTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get partId => $composableBuilder(
    column: $table.partId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<double> get quantityReserved => $composableBuilder(
    column: $table.quantityReserved,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<double> get quantityIssued => $composableBuilder(
    column: $table.quantityIssued,
    builder: (column) => ColumnFilters(column),
  );
}

class $$WorkOrderPartLinesTableOrderingComposer
    extends Composer<_$AppDatabase, $WorkOrderPartLinesTable> {
  $$WorkOrderPartLinesTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get partId => $composableBuilder(
    column: $table.partId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<double> get quantityReserved => $composableBuilder(
    column: $table.quantityReserved,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<double> get quantityIssued => $composableBuilder(
    column: $table.quantityIssued,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$WorkOrderPartLinesTableAnnotationComposer
    extends Composer<_$AppDatabase, $WorkOrderPartLinesTable> {
  $$WorkOrderPartLinesTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get partId =>
      $composableBuilder(column: $table.partId, builder: (column) => column);

  GeneratedColumn<double> get quantityReserved => $composableBuilder(
    column: $table.quantityReserved,
    builder: (column) => column,
  );

  GeneratedColumn<double> get quantityIssued => $composableBuilder(
    column: $table.quantityIssued,
    builder: (column) => column,
  );
}

class $$WorkOrderPartLinesTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $WorkOrderPartLinesTable,
          WorkOrderPartLine,
          $$WorkOrderPartLinesTableFilterComposer,
          $$WorkOrderPartLinesTableOrderingComposer,
          $$WorkOrderPartLinesTableAnnotationComposer,
          $$WorkOrderPartLinesTableCreateCompanionBuilder,
          $$WorkOrderPartLinesTableUpdateCompanionBuilder,
          (
            WorkOrderPartLine,
            BaseReferences<
              _$AppDatabase,
              $WorkOrderPartLinesTable,
              WorkOrderPartLine
            >,
          ),
          WorkOrderPartLine,
          PrefetchHooks Function()
        > {
  $$WorkOrderPartLinesTableTableManager(
    _$AppDatabase db,
    $WorkOrderPartLinesTable table,
  ) : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$WorkOrderPartLinesTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$WorkOrderPartLinesTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$WorkOrderPartLinesTableAnnotationComposer(
                $db: db,
                $table: table,
              ),
          updateCompanionCallback:
              ({
                Value<String> workOrderId = const Value.absent(),
                Value<String> partId = const Value.absent(),
                Value<double> quantityReserved = const Value.absent(),
                Value<double> quantityIssued = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => WorkOrderPartLinesCompanion(
                workOrderId: workOrderId,
                partId: partId,
                quantityReserved: quantityReserved,
                quantityIssued: quantityIssued,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String workOrderId,
                required String partId,
                Value<double> quantityReserved = const Value.absent(),
                Value<double> quantityIssued = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => WorkOrderPartLinesCompanion.insert(
                workOrderId: workOrderId,
                partId: partId,
                quantityReserved: quantityReserved,
                quantityIssued: quantityIssued,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$WorkOrderPartLinesTable, WorkOrderPartLine>(
                    table,
                  ),
                  BaseReferences<
                    _$AppDatabase,
                    $WorkOrderPartLinesTable,
                    WorkOrderPartLine
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$WorkOrderPartLinesTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $WorkOrderPartLinesTable,
      WorkOrderPartLine,
      $$WorkOrderPartLinesTableFilterComposer,
      $$WorkOrderPartLinesTableOrderingComposer,
      $$WorkOrderPartLinesTableAnnotationComposer,
      $$WorkOrderPartLinesTableCreateCompanionBuilder,
      $$WorkOrderPartLinesTableUpdateCompanionBuilder,
      (
        WorkOrderPartLine,
        BaseReferences<
          _$AppDatabase,
          $WorkOrderPartLinesTable,
          WorkOrderPartLine
        >,
      ),
      WorkOrderPartLine,
      PrefetchHooks Function()
    >;
typedef $$StockMovementsTableCreateCompanionBuilder =
    StockMovementsCompanion Function({
      required String id,
      required String workOrderId,
      required String partId,
      required String type,
      required double quantity,
      required DateTime occurredAt,
      Value<bool> pending,
      Value<int> rowid,
    });
typedef $$StockMovementsTableUpdateCompanionBuilder =
    StockMovementsCompanion Function({
      Value<String> id,
      Value<String> workOrderId,
      Value<String> partId,
      Value<String> type,
      Value<double> quantity,
      Value<DateTime> occurredAt,
      Value<bool> pending,
      Value<int> rowid,
    });

class $$StockMovementsTableFilterComposer
    extends Composer<_$AppDatabase, $StockMovementsTable> {
  $$StockMovementsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get partId => $composableBuilder(
    column: $table.partId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get type => $composableBuilder(
    column: $table.type,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<double> get quantity => $composableBuilder(
    column: $table.quantity,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get occurredAt => $composableBuilder(
    column: $table.occurredAt,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<bool> get pending => $composableBuilder(
    column: $table.pending,
    builder: (column) => ColumnFilters(column),
  );
}

class $$StockMovementsTableOrderingComposer
    extends Composer<_$AppDatabase, $StockMovementsTable> {
  $$StockMovementsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get partId => $composableBuilder(
    column: $table.partId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get type => $composableBuilder(
    column: $table.type,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<double> get quantity => $composableBuilder(
    column: $table.quantity,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get occurredAt => $composableBuilder(
    column: $table.occurredAt,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<bool> get pending => $composableBuilder(
    column: $table.pending,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$StockMovementsTableAnnotationComposer
    extends Composer<_$AppDatabase, $StockMovementsTable> {
  $$StockMovementsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get partId =>
      $composableBuilder(column: $table.partId, builder: (column) => column);

  GeneratedColumn<String> get type =>
      $composableBuilder(column: $table.type, builder: (column) => column);

  GeneratedColumn<double> get quantity =>
      $composableBuilder(column: $table.quantity, builder: (column) => column);

  GeneratedColumn<DateTime> get occurredAt => $composableBuilder(
    column: $table.occurredAt,
    builder: (column) => column,
  );

  GeneratedColumn<bool> get pending =>
      $composableBuilder(column: $table.pending, builder: (column) => column);
}

class $$StockMovementsTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $StockMovementsTable,
          StockMovement,
          $$StockMovementsTableFilterComposer,
          $$StockMovementsTableOrderingComposer,
          $$StockMovementsTableAnnotationComposer,
          $$StockMovementsTableCreateCompanionBuilder,
          $$StockMovementsTableUpdateCompanionBuilder,
          (
            StockMovement,
            BaseReferences<_$AppDatabase, $StockMovementsTable, StockMovement>,
          ),
          StockMovement,
          PrefetchHooks Function()
        > {
  $$StockMovementsTableTableManager(
    _$AppDatabase db,
    $StockMovementsTable table,
  ) : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$StockMovementsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$StockMovementsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$StockMovementsTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> workOrderId = const Value.absent(),
                Value<String> partId = const Value.absent(),
                Value<String> type = const Value.absent(),
                Value<double> quantity = const Value.absent(),
                Value<DateTime> occurredAt = const Value.absent(),
                Value<bool> pending = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => StockMovementsCompanion(
                id: id,
                workOrderId: workOrderId,
                partId: partId,
                type: type,
                quantity: quantity,
                occurredAt: occurredAt,
                pending: pending,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String workOrderId,
                required String partId,
                required String type,
                required double quantity,
                required DateTime occurredAt,
                Value<bool> pending = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => StockMovementsCompanion.insert(
                id: id,
                workOrderId: workOrderId,
                partId: partId,
                type: type,
                quantity: quantity,
                occurredAt: occurredAt,
                pending: pending,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$StockMovementsTable, StockMovement>(table),
                  BaseReferences<
                    _$AppDatabase,
                    $StockMovementsTable,
                    StockMovement
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$StockMovementsTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $StockMovementsTable,
      StockMovement,
      $$StockMovementsTableFilterComposer,
      $$StockMovementsTableOrderingComposer,
      $$StockMovementsTableAnnotationComposer,
      $$StockMovementsTableCreateCompanionBuilder,
      $$StockMovementsTableUpdateCompanionBuilder,
      (
        StockMovement,
        BaseReferences<_$AppDatabase, $StockMovementsTable, StockMovement>,
      ),
      StockMovement,
      PrefetchHooks Function()
    >;
typedef $$WorkRequestsTableCreateCompanionBuilder =
    WorkRequestsCompanion Function({
      required String id,
      required String equipmentId,
      required String description,
      required String urgency,
      required bool equipmentStopped,
      required DateTime observedAt,
      Value<String?> number,
      Value<bool> pending,
      Value<int> rowid,
    });
typedef $$WorkRequestsTableUpdateCompanionBuilder =
    WorkRequestsCompanion Function({
      Value<String> id,
      Value<String> equipmentId,
      Value<String> description,
      Value<String> urgency,
      Value<bool> equipmentStopped,
      Value<DateTime> observedAt,
      Value<String?> number,
      Value<bool> pending,
      Value<int> rowid,
    });

class $$WorkRequestsTableFilterComposer
    extends Composer<_$AppDatabase, $WorkRequestsTable> {
  $$WorkRequestsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get description => $composableBuilder(
    column: $table.description,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get urgency => $composableBuilder(
    column: $table.urgency,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<bool> get equipmentStopped => $composableBuilder(
    column: $table.equipmentStopped,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get observedAt => $composableBuilder(
    column: $table.observedAt,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get number => $composableBuilder(
    column: $table.number,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<bool> get pending => $composableBuilder(
    column: $table.pending,
    builder: (column) => ColumnFilters(column),
  );
}

class $$WorkRequestsTableOrderingComposer
    extends Composer<_$AppDatabase, $WorkRequestsTable> {
  $$WorkRequestsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get description => $composableBuilder(
    column: $table.description,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get urgency => $composableBuilder(
    column: $table.urgency,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<bool> get equipmentStopped => $composableBuilder(
    column: $table.equipmentStopped,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get observedAt => $composableBuilder(
    column: $table.observedAt,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get number => $composableBuilder(
    column: $table.number,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<bool> get pending => $composableBuilder(
    column: $table.pending,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$WorkRequestsTableAnnotationComposer
    extends Composer<_$AppDatabase, $WorkRequestsTable> {
  $$WorkRequestsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get equipmentId => $composableBuilder(
    column: $table.equipmentId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get description => $composableBuilder(
    column: $table.description,
    builder: (column) => column,
  );

  GeneratedColumn<String> get urgency =>
      $composableBuilder(column: $table.urgency, builder: (column) => column);

  GeneratedColumn<bool> get equipmentStopped => $composableBuilder(
    column: $table.equipmentStopped,
    builder: (column) => column,
  );

  GeneratedColumn<DateTime> get observedAt => $composableBuilder(
    column: $table.observedAt,
    builder: (column) => column,
  );

  GeneratedColumn<String> get number =>
      $composableBuilder(column: $table.number, builder: (column) => column);

  GeneratedColumn<bool> get pending =>
      $composableBuilder(column: $table.pending, builder: (column) => column);
}

class $$WorkRequestsTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $WorkRequestsTable,
          WorkRequest,
          $$WorkRequestsTableFilterComposer,
          $$WorkRequestsTableOrderingComposer,
          $$WorkRequestsTableAnnotationComposer,
          $$WorkRequestsTableCreateCompanionBuilder,
          $$WorkRequestsTableUpdateCompanionBuilder,
          (
            WorkRequest,
            BaseReferences<_$AppDatabase, $WorkRequestsTable, WorkRequest>,
          ),
          WorkRequest,
          PrefetchHooks Function()
        > {
  $$WorkRequestsTableTableManager(_$AppDatabase db, $WorkRequestsTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$WorkRequestsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$WorkRequestsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$WorkRequestsTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> equipmentId = const Value.absent(),
                Value<String> description = const Value.absent(),
                Value<String> urgency = const Value.absent(),
                Value<bool> equipmentStopped = const Value.absent(),
                Value<DateTime> observedAt = const Value.absent(),
                Value<String?> number = const Value.absent(),
                Value<bool> pending = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => WorkRequestsCompanion(
                id: id,
                equipmentId: equipmentId,
                description: description,
                urgency: urgency,
                equipmentStopped: equipmentStopped,
                observedAt: observedAt,
                number: number,
                pending: pending,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String equipmentId,
                required String description,
                required String urgency,
                required bool equipmentStopped,
                required DateTime observedAt,
                Value<String?> number = const Value.absent(),
                Value<bool> pending = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => WorkRequestsCompanion.insert(
                id: id,
                equipmentId: equipmentId,
                description: description,
                urgency: urgency,
                equipmentStopped: equipmentStopped,
                observedAt: observedAt,
                number: number,
                pending: pending,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$WorkRequestsTable, WorkRequest>(table),
                  BaseReferences<
                    _$AppDatabase,
                    $WorkRequestsTable,
                    WorkRequest
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$WorkRequestsTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $WorkRequestsTable,
      WorkRequest,
      $$WorkRequestsTableFilterComposer,
      $$WorkRequestsTableOrderingComposer,
      $$WorkRequestsTableAnnotationComposer,
      $$WorkRequestsTableCreateCompanionBuilder,
      $$WorkRequestsTableUpdateCompanionBuilder,
      (
        WorkRequest,
        BaseReferences<_$AppDatabase, $WorkRequestsTable, WorkRequest>,
      ),
      WorkRequest,
      PrefetchHooks Function()
    >;
typedef $$PendingOperationsTableCreateCompanionBuilder =
    PendingOperationsCompanion Function({
      Value<int> seq,
      required String id,
      required String type,
      required String entityType,
      required String entityId,
      required String groupId,
      Value<String?> sendGroup,
      Value<int?> baseVersion,
      required String payload,
      required DateTime createdAt,
      Value<int> attempts,
      Value<String?> lastError,
      Value<String?> lastErrorCode,
      Value<String> state,
    });
typedef $$PendingOperationsTableUpdateCompanionBuilder =
    PendingOperationsCompanion Function({
      Value<int> seq,
      Value<String> id,
      Value<String> type,
      Value<String> entityType,
      Value<String> entityId,
      Value<String> groupId,
      Value<String?> sendGroup,
      Value<int?> baseVersion,
      Value<String> payload,
      Value<DateTime> createdAt,
      Value<int> attempts,
      Value<String?> lastError,
      Value<String?> lastErrorCode,
      Value<String> state,
    });

class $$PendingOperationsTableFilterComposer
    extends Composer<_$AppDatabase, $PendingOperationsTable> {
  $$PendingOperationsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<int> get seq => $composableBuilder(
    column: $table.seq,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get type => $composableBuilder(
    column: $table.type,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get entityType => $composableBuilder(
    column: $table.entityType,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get entityId => $composableBuilder(
    column: $table.entityId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get groupId => $composableBuilder(
    column: $table.groupId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get sendGroup => $composableBuilder(
    column: $table.sendGroup,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get baseVersion => $composableBuilder(
    column: $table.baseVersion,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get payload => $composableBuilder(
    column: $table.payload,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get createdAt => $composableBuilder(
    column: $table.createdAt,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get attempts => $composableBuilder(
    column: $table.attempts,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get lastError => $composableBuilder(
    column: $table.lastError,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get lastErrorCode => $composableBuilder(
    column: $table.lastErrorCode,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get state => $composableBuilder(
    column: $table.state,
    builder: (column) => ColumnFilters(column),
  );
}

class $$PendingOperationsTableOrderingComposer
    extends Composer<_$AppDatabase, $PendingOperationsTable> {
  $$PendingOperationsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<int> get seq => $composableBuilder(
    column: $table.seq,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get type => $composableBuilder(
    column: $table.type,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get entityType => $composableBuilder(
    column: $table.entityType,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get entityId => $composableBuilder(
    column: $table.entityId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get groupId => $composableBuilder(
    column: $table.groupId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get sendGroup => $composableBuilder(
    column: $table.sendGroup,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get baseVersion => $composableBuilder(
    column: $table.baseVersion,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get payload => $composableBuilder(
    column: $table.payload,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get createdAt => $composableBuilder(
    column: $table.createdAt,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get attempts => $composableBuilder(
    column: $table.attempts,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get lastError => $composableBuilder(
    column: $table.lastError,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get lastErrorCode => $composableBuilder(
    column: $table.lastErrorCode,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get state => $composableBuilder(
    column: $table.state,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$PendingOperationsTableAnnotationComposer
    extends Composer<_$AppDatabase, $PendingOperationsTable> {
  $$PendingOperationsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<int> get seq =>
      $composableBuilder(column: $table.seq, builder: (column) => column);

  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get type =>
      $composableBuilder(column: $table.type, builder: (column) => column);

  GeneratedColumn<String> get entityType => $composableBuilder(
    column: $table.entityType,
    builder: (column) => column,
  );

  GeneratedColumn<String> get entityId =>
      $composableBuilder(column: $table.entityId, builder: (column) => column);

  GeneratedColumn<String> get groupId =>
      $composableBuilder(column: $table.groupId, builder: (column) => column);

  GeneratedColumn<String> get sendGroup =>
      $composableBuilder(column: $table.sendGroup, builder: (column) => column);

  GeneratedColumn<int> get baseVersion => $composableBuilder(
    column: $table.baseVersion,
    builder: (column) => column,
  );

  GeneratedColumn<String> get payload =>
      $composableBuilder(column: $table.payload, builder: (column) => column);

  GeneratedColumn<DateTime> get createdAt =>
      $composableBuilder(column: $table.createdAt, builder: (column) => column);

  GeneratedColumn<int> get attempts =>
      $composableBuilder(column: $table.attempts, builder: (column) => column);

  GeneratedColumn<String> get lastError =>
      $composableBuilder(column: $table.lastError, builder: (column) => column);

  GeneratedColumn<String> get lastErrorCode => $composableBuilder(
    column: $table.lastErrorCode,
    builder: (column) => column,
  );

  GeneratedColumn<String> get state =>
      $composableBuilder(column: $table.state, builder: (column) => column);
}

class $$PendingOperationsTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $PendingOperationsTable,
          PendingOperation,
          $$PendingOperationsTableFilterComposer,
          $$PendingOperationsTableOrderingComposer,
          $$PendingOperationsTableAnnotationComposer,
          $$PendingOperationsTableCreateCompanionBuilder,
          $$PendingOperationsTableUpdateCompanionBuilder,
          (
            PendingOperation,
            BaseReferences<
              _$AppDatabase,
              $PendingOperationsTable,
              PendingOperation
            >,
          ),
          PendingOperation,
          PrefetchHooks Function()
        > {
  $$PendingOperationsTableTableManager(
    _$AppDatabase db,
    $PendingOperationsTable table,
  ) : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$PendingOperationsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$PendingOperationsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$PendingOperationsTableAnnotationComposer(
                $db: db,
                $table: table,
              ),
          updateCompanionCallback:
              ({
                Value<int> seq = const Value.absent(),
                Value<String> id = const Value.absent(),
                Value<String> type = const Value.absent(),
                Value<String> entityType = const Value.absent(),
                Value<String> entityId = const Value.absent(),
                Value<String> groupId = const Value.absent(),
                Value<String?> sendGroup = const Value.absent(),
                Value<int?> baseVersion = const Value.absent(),
                Value<String> payload = const Value.absent(),
                Value<DateTime> createdAt = const Value.absent(),
                Value<int> attempts = const Value.absent(),
                Value<String?> lastError = const Value.absent(),
                Value<String?> lastErrorCode = const Value.absent(),
                Value<String> state = const Value.absent(),
              }) => PendingOperationsCompanion(
                seq: seq,
                id: id,
                type: type,
                entityType: entityType,
                entityId: entityId,
                groupId: groupId,
                sendGroup: sendGroup,
                baseVersion: baseVersion,
                payload: payload,
                createdAt: createdAt,
                attempts: attempts,
                lastError: lastError,
                lastErrorCode: lastErrorCode,
                state: state,
              ),
          createCompanionCallback:
              ({
                Value<int> seq = const Value.absent(),
                required String id,
                required String type,
                required String entityType,
                required String entityId,
                required String groupId,
                Value<String?> sendGroup = const Value.absent(),
                Value<int?> baseVersion = const Value.absent(),
                required String payload,
                required DateTime createdAt,
                Value<int> attempts = const Value.absent(),
                Value<String?> lastError = const Value.absent(),
                Value<String?> lastErrorCode = const Value.absent(),
                Value<String> state = const Value.absent(),
              }) => PendingOperationsCompanion.insert(
                seq: seq,
                id: id,
                type: type,
                entityType: entityType,
                entityId: entityId,
                groupId: groupId,
                sendGroup: sendGroup,
                baseVersion: baseVersion,
                payload: payload,
                createdAt: createdAt,
                attempts: attempts,
                lastError: lastError,
                lastErrorCode: lastErrorCode,
                state: state,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$PendingOperationsTable, PendingOperation>(table),
                  BaseReferences<
                    _$AppDatabase,
                    $PendingOperationsTable,
                    PendingOperation
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$PendingOperationsTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $PendingOperationsTable,
      PendingOperation,
      $$PendingOperationsTableFilterComposer,
      $$PendingOperationsTableOrderingComposer,
      $$PendingOperationsTableAnnotationComposer,
      $$PendingOperationsTableCreateCompanionBuilder,
      $$PendingOperationsTableUpdateCompanionBuilder,
      (
        PendingOperation,
        BaseReferences<
          _$AppDatabase,
          $PendingOperationsTable,
          PendingOperation
        >,
      ),
      PendingOperation,
      PrefetchHooks Function()
    >;
typedef $$SyncConflictsTableCreateCompanionBuilder =
    SyncConflictsCompanion Function({
      required String id,
      required String workOrderId,
      Value<String?> taskId,
      Value<String?> kind,
      Value<String?> field,
      Value<String> status,
      Value<String?> resolution,
      required DateTime seenAt,
      Value<int> rowid,
    });
typedef $$SyncConflictsTableUpdateCompanionBuilder =
    SyncConflictsCompanion Function({
      Value<String> id,
      Value<String> workOrderId,
      Value<String?> taskId,
      Value<String?> kind,
      Value<String?> field,
      Value<String> status,
      Value<String?> resolution,
      Value<DateTime> seenAt,
      Value<int> rowid,
    });

class $$SyncConflictsTableFilterComposer
    extends Composer<_$AppDatabase, $SyncConflictsTable> {
  $$SyncConflictsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get taskId => $composableBuilder(
    column: $table.taskId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get kind => $composableBuilder(
    column: $table.kind,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get field => $composableBuilder(
    column: $table.field,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get status => $composableBuilder(
    column: $table.status,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get resolution => $composableBuilder(
    column: $table.resolution,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get seenAt => $composableBuilder(
    column: $table.seenAt,
    builder: (column) => ColumnFilters(column),
  );
}

class $$SyncConflictsTableOrderingComposer
    extends Composer<_$AppDatabase, $SyncConflictsTable> {
  $$SyncConflictsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get taskId => $composableBuilder(
    column: $table.taskId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get kind => $composableBuilder(
    column: $table.kind,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get field => $composableBuilder(
    column: $table.field,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get status => $composableBuilder(
    column: $table.status,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get resolution => $composableBuilder(
    column: $table.resolution,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get seenAt => $composableBuilder(
    column: $table.seenAt,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$SyncConflictsTableAnnotationComposer
    extends Composer<_$AppDatabase, $SyncConflictsTable> {
  $$SyncConflictsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get workOrderId => $composableBuilder(
    column: $table.workOrderId,
    builder: (column) => column,
  );

  GeneratedColumn<String> get taskId =>
      $composableBuilder(column: $table.taskId, builder: (column) => column);

  GeneratedColumn<String> get kind =>
      $composableBuilder(column: $table.kind, builder: (column) => column);

  GeneratedColumn<String> get field =>
      $composableBuilder(column: $table.field, builder: (column) => column);

  GeneratedColumn<String> get status =>
      $composableBuilder(column: $table.status, builder: (column) => column);

  GeneratedColumn<String> get resolution => $composableBuilder(
    column: $table.resolution,
    builder: (column) => column,
  );

  GeneratedColumn<DateTime> get seenAt =>
      $composableBuilder(column: $table.seenAt, builder: (column) => column);
}

class $$SyncConflictsTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $SyncConflictsTable,
          SyncConflictEntry,
          $$SyncConflictsTableFilterComposer,
          $$SyncConflictsTableOrderingComposer,
          $$SyncConflictsTableAnnotationComposer,
          $$SyncConflictsTableCreateCompanionBuilder,
          $$SyncConflictsTableUpdateCompanionBuilder,
          (
            SyncConflictEntry,
            BaseReferences<
              _$AppDatabase,
              $SyncConflictsTable,
              SyncConflictEntry
            >,
          ),
          SyncConflictEntry,
          PrefetchHooks Function()
        > {
  $$SyncConflictsTableTableManager(_$AppDatabase db, $SyncConflictsTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$SyncConflictsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$SyncConflictsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$SyncConflictsTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> workOrderId = const Value.absent(),
                Value<String?> taskId = const Value.absent(),
                Value<String?> kind = const Value.absent(),
                Value<String?> field = const Value.absent(),
                Value<String> status = const Value.absent(),
                Value<String?> resolution = const Value.absent(),
                Value<DateTime> seenAt = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => SyncConflictsCompanion(
                id: id,
                workOrderId: workOrderId,
                taskId: taskId,
                kind: kind,
                field: field,
                status: status,
                resolution: resolution,
                seenAt: seenAt,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String workOrderId,
                Value<String?> taskId = const Value.absent(),
                Value<String?> kind = const Value.absent(),
                Value<String?> field = const Value.absent(),
                Value<String> status = const Value.absent(),
                Value<String?> resolution = const Value.absent(),
                required DateTime seenAt,
                Value<int> rowid = const Value.absent(),
              }) => SyncConflictsCompanion.insert(
                id: id,
                workOrderId: workOrderId,
                taskId: taskId,
                kind: kind,
                field: field,
                status: status,
                resolution: resolution,
                seenAt: seenAt,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$SyncConflictsTable, SyncConflictEntry>(table),
                  BaseReferences<
                    _$AppDatabase,
                    $SyncConflictsTable,
                    SyncConflictEntry
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$SyncConflictsTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $SyncConflictsTable,
      SyncConflictEntry,
      $$SyncConflictsTableFilterComposer,
      $$SyncConflictsTableOrderingComposer,
      $$SyncConflictsTableAnnotationComposer,
      $$SyncConflictsTableCreateCompanionBuilder,
      $$SyncConflictsTableUpdateCompanionBuilder,
      (
        SyncConflictEntry,
        BaseReferences<_$AppDatabase, $SyncConflictsTable, SyncConflictEntry>,
      ),
      SyncConflictEntry,
      PrefetchHooks Function()
    >;

class $AppDatabaseManager {
  final _$AppDatabase _db;
  $AppDatabaseManager(this._db);
  $$LocalUsersTableTableManager get localUsers =>
      $$LocalUsersTableTableManager(_db, _db.localUsers);
  $$SyncStateEntriesTableTableManager get syncStateEntries =>
      $$SyncStateEntriesTableTableManager(_db, _db.syncStateEntries);
  $$EquipmentItemsTableTableManager get equipmentItems =>
      $$EquipmentItemsTableTableManager(_db, _db.equipmentItems);
  $$MetersTableTableManager get meters =>
      $$MetersTableTableManager(_db, _db.meters);
  $$MeterReadingsTableTableManager get meterReadings =>
      $$MeterReadingsTableTableManager(_db, _db.meterReadings);
  $$EquipmentDocumentsTableTableManager get equipmentDocuments =>
      $$EquipmentDocumentsTableTableManager(_db, _db.equipmentDocuments);
  $$EquipmentHistoryEntriesTableTableManager get equipmentHistoryEntries =>
      $$EquipmentHistoryEntriesTableTableManager(
        _db,
        _db.equipmentHistoryEntries,
      );
  $$WorkOrdersTableTableManager get workOrders =>
      $$WorkOrdersTableTableManager(_db, _db.workOrders);
  $$WorkOrderTasksTableTableManager get workOrderTasks =>
      $$WorkOrderTasksTableTableManager(_db, _db.workOrderTasks);
  $$LockoutStepsTableTableManager get lockoutSteps =>
      $$LockoutStepsTableTableManager(_db, _db.lockoutSteps);
  $$LaborEntriesTableTableManager get laborEntries =>
      $$LaborEntriesTableTableManager(_db, _db.laborEntries);
  $$AttachmentsTableTableManager get attachments =>
      $$AttachmentsTableTableManager(_db, _db.attachments);
  $$FailureCodesTableTableManager get failureCodes =>
      $$FailureCodesTableTableManager(_db, _db.failureCodes);
  $$PartsTableTableManager get parts =>
      $$PartsTableTableManager(_db, _db.parts);
  $$EquipmentPartsTableTableManager get equipmentParts =>
      $$EquipmentPartsTableTableManager(_db, _db.equipmentParts);
  $$WorkOrderPartLinesTableTableManager get workOrderPartLines =>
      $$WorkOrderPartLinesTableTableManager(_db, _db.workOrderPartLines);
  $$StockMovementsTableTableManager get stockMovements =>
      $$StockMovementsTableTableManager(_db, _db.stockMovements);
  $$WorkRequestsTableTableManager get workRequests =>
      $$WorkRequestsTableTableManager(_db, _db.workRequests);
  $$PendingOperationsTableTableManager get pendingOperations =>
      $$PendingOperationsTableTableManager(_db, _db.pendingOperations);
  $$SyncConflictsTableTableManager get syncConflicts =>
      $$SyncConflictsTableTableManager(_db, _db.syncConflicts);
}
