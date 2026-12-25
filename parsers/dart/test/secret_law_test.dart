// Expected strings are synx-core's output for the same document.
import 'package:synx/synx.dart';
import 'package:test/test.dart';

String active(String src, [Map<String, String> env = const {}]) =>
    toJson(parseFullActive('!active\n$src', SynxOptions()..env = env).root);

void main() {
  test('no error quotes a value of a :secret group', () {
    expect(active('db:secret\n  port[max:5] 7731\n  k:calc hunter2 + 1\n'), isNot(anyOf(contains('7731'), contains('hunter2'))));
    expect(active('pin[max:3]:secret hunter2\n'), '{"pin":"CONSTRAINT_ERR: \'pin\' value [SECRET] exceeds max 3"}');
  });

  test('a path under :secret is not quoted', () {
    expect(active('password:secret:include /hunter2\n'), isNot(contains('hunter2')));
    expect(active('password:secret:watch ../hunter2\n'), isNot(contains('hunter2')));
    expect(active('password:secret:include hunter2\n'), isNot(contains('hunter2')));
  });

  test('a dash line that asks for :secret is masked', () {
    expect(active("l\n  - token:secret hunter2\n  - token:env:secret PW\n  - token':secret 'hunter2\n  - plain\n"),
        isNot(contains('hunter2')));
    expect(active('l\n  - admin:secret\n  - "a:secret b"\n'), '{"l":["admin:secret","a:secret b"]}');
  });

  test('an item that opens with a bare :secret hides its lines', () {
    expect(active('l\n  - db:secret\n    pass hunter2\n'), '{"l":[{"db":{},"pass":"[SECRET]"}]}');
  });

  test('key lines under a list-making marker keep its :secret', () {
    expect(active('geo:secret:geo\n  US hunter2\n  DE hunter2\n'), isNot(contains('hunter2')));
  });

  test('brackets after :secret do not turn it off', () {
    expect(active('k:secret[required] hunter2\n'), isNot(contains('hunter2')));
  });

  test('a custom marker sees the mask', () {
    final seen = <Object?>[];
    parseFullActive(
        '!active\ng:secret\n  k:mine:default:hunter2 hunter2\n',
        SynxOptions()
          ..env = {}
          ..markerFns = {
            'mine': (key, args, value) {
              seen..add(args.join(':'))..add(value is SynxSecret ? 'masked' : toJson(value));
              return value;
            }
          });
    expect(seen, isNotEmpty);
    expect(seen.join(' '), isNot(contains('hunter2')));
  });

  test('copies made by :env and :split are charged', () {
    final big = 'x,' * 40000;
    final sb = StringBuffer('big $big\n');
    for (var i = 0; i < 2000; i++) {
      sb.write('k$i:ref:split big\n');
    }
    expect(active(sb.toString()), contains('LIMIT_ERR'));
    final env = StringBuffer();
    for (var i = 0; i < 20000; i++) {
      env.write('k$i:env V\n');
    }
    expect(active(env.toString(), {'V': 'v' * 8192}), contains('LIMIT_ERR'));
  });
}
