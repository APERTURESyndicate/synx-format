// Every document holds the needle under `:secret` and tries to get it out.
const NEEDLE = 'hunter2';
const active = (...lines) => ['!active', ...lines].join('\n');

const documents = {
  'descendant of a secret group': active('db:secret', '  password hunter2', '  deeper', '    pw hunter2',
    'leak:alias db.password', 'leak2:ref db.deeper.pw', 'leak3:alias db', 'leak4:spam:9 db.password'),
  'reference inside the secret group': active('db:secret', '  password hunter2', '  self:alias db', '  copy:ref db.password'),
  'through an aliased container': active('vault', '  pw:secret hunter2', 'box:alias vault', 'leak:alias box.pw'),
  'forward reference': active('leak:alias pw', 'pw:secret hunter2'),
  'inherited from a secret group': active('_base:secret', '  pw hunter2', 'db:inherit:_base', '  user bob',
    'leak:alias db.pw', 'db2:inherit:_base'),
  'inherited secret field': active('_base', '  pw:secret hunter2', 'db:inherit:_base', '  user bob', 'leak:alias db.pw'),
  'keys holding dots': active('a.b:secret hunter2', 'a', '  b.c:secret hunter2', 'x.y', '  z:secret hunter2', 'leak:alias a.b'),
  'spam from parent scope': active('g', '  pw:secret hunter2', '  leak:spam:9:1 pw', 'top:secret hunter2', 'h', '  l:spam:9 top'),
  'spam on a secret': active('pw:spam:1:60:secret hunter2', 'pw2:secret:spam:0 hunter2'),
  'alias spelled oddly': active('pw:secret hunter2', 'l1:alias "pw"', "l2:alias 'pw'", 'l3:ref pw # note'),
  'calc and i18n': active('pin:secret hunter2', 'sum:calc pin + 1', 'msg:i18n:pin', '  en', '    other {count}',
    't:i18n:secret', '  en hunter2', 'u:alias t'),
  'interpolation and templates': active('pw:secret hunter2', 'a {pw}', 'b:template {pw}', 'c:join', '  - {pw}',
    'd:map:pw', '  - x y', 'e:replace:a:b {pw}', 'f:format:%s {pw}', 'g:split {pw}'),
  'lists under secret': active('l:secret', '  - hunter2', '  - b', 's:secret:sort', '  - hunter2',
    'u:secret:unique', '  - hunter2', 'm:secret:sum', '  - hunter2', 'r:secret:random', '  - hunter2',
    'j:secret:join', '  - hunter2', 'first:alias l'),
  'list items': active('users', '  - name a', '    pw:secret hunter2', '  - token:secret hunter2', '    note n',
    'leak:alias users'),
  'secret chains': active('a:secret:default:hunter2', 'b:default:hunter2:secret', 'c:secret:env SYNX_VSCODE_SECRET',
    'd:secret:fallback:hunter2', 'e:secret:split hunter2', 'f:env:secret:default:hunter2 SYNX_VSCODE_UNSET', 'x:alias c'),
  'constraints, casts and blocks': active('a[enum:x|b]:secret hunter2', 'c:secret |',
    '  hunter2', 'd(string):secret hunter2', 'e[min:3]:secret hunter2'),
  'diagnostics on a secret': active('a:alias:secret hunter2', 'b:calc:secret hunter2', 'c:include:secret hunter2',
    'd:template:secret {hunter2}', 'e:inherit:secret hunter2', 'f:secret:hunter2 x', 'g:i18n:hunter2:secret',
    'h:secret', '  i:alias hunter2'),
  'inlay sources': active('pin:secret 987654', 'twice:calc pin * 2', 'p:secret:calc 1 + 2'),
  'inherit with text after the marker': active('base', '  a 1', 'db:secret', '  child:inherit base', '    pw hunter2'),
  'block comment between an item head and its keys': active('l', '  - name a', '###', 'c', '###', '    pw:secret hunter2',
    '  - name b', '    db:secret', '###', 'c', '###', '      pw hunter2'),
  'key lines the editor cannot read': active('a(a-b):secret hunter2', 'b(a b):secret |', '  hunter2 tail',
    'g(x-y):secret', '  inner hunter2'),
  'declared twice': active('pw:secret a', 'pw hunter2', 'leak:alias pw'),
};

// Lines the core does not take as secret but that look like it: the editor
// views hide them, JSON and the frozen file show what the core shows.
const lookalikeDocument = '!active\nc[x]y:secret hunter2\nd(a)(b):secret hunter2';

// Without `!active` markers do nothing, so JSON and preview carry the text as
// the core does; the views that only show the source still hide it.
const staticDocument = 'pw:secret hunter2\nl:secret\n  - hunter2';

module.exports = { documents, staticDocument, lookalikeDocument, NEEDLE };
