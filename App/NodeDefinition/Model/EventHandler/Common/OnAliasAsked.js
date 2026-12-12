let nodeToSuffixPos = {
  'idBinaryBoolExp':            ['*', '*', 'BinaryBoolOpe'],
  'idBinaryColorExp':           ['*', '*', 'BinaryColorOpe'],
  'idFourArithExp':             ['*', '*', 'FourArithOpe'],
  'idMaxMinExp':                ['*', '*', 'MaxMinOpe'],
  'idNumRoundExp':              ['*', '*', 'NumRoundOpe'],
  'idCheckNumTypeExp':          ['*', '*', 'Function'],
  'idNumListMaxMinExp':         ['*', '*', 'MaxMinOpe'],
  'idStrListMaxMinExp':         ['*', '*', 'MaxMinOpe'],
  'idMeasureSoundPressureExp':  ['*', '*', 'MeasureOpe'],
  'idExtensionFuncExp':         ['*', '*', 'ExtensionAddSubOpe'],
  'idExtensionFuncStat':        ['*', '*', 'ExtensionAddSubOpe'],
  'idSpecialNumLiteralExp':     ['*', '*', 'NumLiteral']
};

let nodeToNamePos = {
  'idVoidFuncDef':    ['*', '*', 'FuncName', '*'],
  'idVoidFuncCall':   ['*', 'FuncName', '*'],
  'idMutexBlockDecl': ['*', 'MutexBlockName', '*'],
  'idMutexBlockStat': ['*', 'MutexBlockName', '*'],
  'idSyncTimerDecl':  ['*', 'SyncTimerName', '*'],
  'idSyncTimerVar':   ['*', 'SyncTimerName', '*'],
  'idSemaphoreDecl':  ['*', 'SemaphoreName', '*'],
  'idSemaphoreVar':   ['*', 'SemaphoreName', '*'],

  'idBoolListDecl':    ['*', 'ListName', '*'],
  'idBoolList':        ['*', 'ListName', '*'],
  'idBoolListArg':     ['*', 'ListName', '*'],
  'idBoolListOutArg':  ['*', 'ListName', '*'],
  'idBoolVarDecl':     ['*', 'VarName', '*'],
  'idBoolVar':         ['*', 'VarName', '*'],
  'idBoolArg':         ['*', 'VarName', '*'],
  'idBoolOutArg':      ['*', 'VarName', '*'],

  'idColorListDecl':   ['*', 'ListName', '*'],
  'idColorList':       ['*', 'ListName', '*'],
  'idColorListArg':    ['*', 'ListName', '*'],
  'idColorListOutArg': ['*', 'ListName', '*'],
  'idColorVarDecl':    ['*', 'VarName', '*'],
  'idColorVar':        ['*', 'VarName', '*'],
  'idColorArg':        ['*', 'VarName', '*'],
  'idColorOutArg':     ['*', 'VarName', '*'],

  'idNumListDecl':     ['*', 'ListName', '*'],
  'idNumList':         ['*', 'ListName', '*'],
  'idNumListArg':      ['*', 'ListName', '*'],
  'idNumListOutArg':   ['*', 'ListName', '*'],
  'idNumVarDecl':      ['*', 'VarName', '*'],
  'idNumVar':          ['*', 'VarName', '*'],
  'idNumArg':          ['*', 'VarName', '*'],
  'idNumOutArg':       ['*', 'VarName', '*'],

  'idSoundListDecl':   ['*', 'ListName', '*'],
  'idSoundList':       ['*', 'ListName', '*'],
  'idSoundListArg':    ['*', 'ListName', '*'],
  'idSoundListOutArg': ['*', 'ListName', '*'],
  'idSoundVarDecl':    ['*', 'VarName', '*'],
  'idSoundVar':        ['*', 'VarName', '*'],
  'idSoundArg':        ['*', 'VarName', '*'],
  'idSoundOutArg':     ['*', 'VarName', '*'],

  'idStrListDecl':     ['*', 'ListName', '*'],
  'idStrList':         ['*', 'ListName', '*'],
  'idStrListArg':      ['*', 'ListName', '*'],
  'idStrListOutArg':   ['*', 'ListName', '*'],
  'idStrVarDecl':      ['*', 'VarName', '*'],
  'idStrVar':          ['*', 'VarName', '*'],
  'idStrArg':          ['*', 'VarName', '*'],
  'idStrOutArg':       ['*', 'VarName', '*']
};

let nodeToOptionAndTextId = {
  'idMoveStat':           [ ['*', '*', 'MoveOpe'],     ['node', 'move-opts'] ],
  'idAnyListSpliceStat':  [ ['*', '*', 'Function'],    ['node', 'list-splice-opts'] ],
  'idAnyCompExp':         [ ['*', '*', 'CompOpe'],     ['node', 'math-comp-opts'] ],
  'idNumCompExp':         [ ['*', '*', 'CompOpe'],     ['node', 'math-comp-opts'] ],
  'idStrCompExp':         [ ['*', '*', 'CompOpe'],     ['node', 'math-comp-opts'] ]
};

function getAliasId() {
  let nodeId = String(bhThis.getId());
  let suffixPos = nodeToSuffixPos[nodeId];
  let part = bhThis.getSymbolName();
  if (suffixPos) {
    part += '${' + bhThis.findDescendantOf(suffixPos).getText() + '}';
  }
  return ['node', 'alias', String(part)]; // String() 必要
}

let alias = String(bhTextDb.get(getAliasId()));

/**
 * エイリアスの ${name} を文字列 (s) で置き換える.
 * s: bhThis から namePos で指定される子孫ノードが持つテキスト.
 */
function replaceName(namePos) {
  let name = String(bhThis.findDescendantOf(namePos).getText());
  return alias.replace('${name}', name);
}

/**
 * エイリアスの ${option} を文字列 (s) で置き換える.
 * s: ID (x) で参照される Text Database の文字列.
 * x: 文字列 (t) を textId に追加した ID.
 * t: bhThis から optionPos で指定される子孫ノードが持つテキスト.
 */
function replaceOption(optionPos, textId) {
  let opt = bhThis.findDescendantOf(optionPos).getText();
  textId = [...textId, opt];
  return alias.replace('${option}', bhTextDb.get(textId));
}

(function() {
  let nodeId = String(bhThis.getId());
  let namePos = nodeToNamePos[nodeId];
  if (namePos) {
    return replaceName(namePos);
  }

  let [option, textId] = nodeToOptionAndTextId[nodeId] ?? [null, null];
  if (option) {
    return replaceOption(option, textId)
  }

  return alias;
})();
