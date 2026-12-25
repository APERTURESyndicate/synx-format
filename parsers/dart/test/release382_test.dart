// Expected strings are synx-core's output for the same document.
import 'dart:io';

import 'package:synx/synx.dart';
import 'package:test/test.dart';

String active(String src, {String? base, String? packagesPath}) => toJson(parseFullActive(
        src,
        SynxOptions()
          ..env = {}
          ..basePath = base
          ..packagesPath = packagesPath)
    .root);

void main() {
  test('a field inherited from a :secret group stays secret', () {
    expect(
        active('!active\nchild:inherit base\nbase:secret\n  p hunter2\n  n 7\nleak:alias child.p\nshown {child.p}\n'),
        '{"base":{"n":"[SECRET]","p":"[SECRET]"},"child":{"n":"[SECRET]","p":"[SECRET]"},'
        '"leak":"[SECRET]","shown":"[SECRET]"}');
  });

  test('the SPAM_ERR of a secret does not name it', () {
    const doc = '!active\nspamkey:secret:spam:1:600 hunter2\n';
    active(doc);
    expect(active(doc), isNot(contains('hunter2')));
  });

  test('the metadata paths of one document are capped', () {
    final sb = StringBuffer('!active\n${'k' * (1 << 20)}\n');
    for (var i = 0; i < 100; i++) {
      sb.write('  g$i\n    v:env X\n');
    }
    expect(parseFull(sb.toString()).truncated, isTrue);
  });

  test(':once leaves a lock with a second name alone', () {
    final outside = Directory.systemTemp.createTempSync('synx-out');
    final dir = Directory.systemTemp.createTempSync('synx-once');
    final victim = File('${outside.path}/victim')..writeAsStringSync('token stolen\n');
    final lock = '${dir.path}/.synx.lock';
    var linked = false;
    for (final command in [
      if (Platform.isWindows) ['cmd', '/c', 'mklink', '/H', lock.replaceAll('/', '\\'), victim.path.replaceAll('/', '\\')],
      if (!Platform.isWindows) ['ln', victim.path, lock],
    ]) {
      linked = Process.runSync(command.first, command.sublist(1)).exitCode == 0;
    }
    expect(linked, isTrue);
    expect(active('!active\ntoken:once\n', base: dir.path), isNot(contains('stolen')));
    expect(victim.readAsStringSync(), 'token stolen\n');
    dir.deleteSync(recursive: true);
    outside.deleteSync(recursive: true);
  });

  test('!use does not follow a link out of the base directory', () {
    final outside = Directory.systemTemp.createTempSync('synx-out');
    final dir = Directory.systemTemp.createTempSync('synx-use');
    File('${outside.path}/main.synx').writeAsStringSync('token outside\n');
    Directory('${dir.path}/synx_packages/@x/y').createSync(recursive: true);
    final link = '${dir.path}/synx_packages/@x/y/src';
    if (Platform.isWindows) {
      // A junction needs no privilege.
      Process.runSync('cmd', ['/c', 'mklink', '/J', link.replaceAll('/', '\\'), outside.path]);
    } else {
      Link(link).createSync(outside.path);
    }
    const doc = '!active\n!use @x/y as p\nv 1\n';
    expect(active(doc, base: dir.path), '{"v":1}');
    // A packages path the host names is its own responsibility.
    expect(active(doc, base: dir.path, packagesPath: 'synx_packages'), '{"p":{"token":"outside"},"v":1}');
    Directory(link).deleteSync();
    dir.deleteSync(recursive: true);
    outside.deleteSync(recursive: true);
  });
}
