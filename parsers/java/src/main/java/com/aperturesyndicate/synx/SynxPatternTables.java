package com.aperturesyndicate.synx;

// Unicode data for SynxPattern, generated from the unicode_tables of regex-syntax 0.8.10
// (Unicode 16.0), the crate synx-core's `regex` uses. Do not edit by hand.
// why: the JDK's own tables are of another Unicode version and lack several properties,
// so a class would hold other members than in the reference.
final class SynxPatternTables {
    private SynxPatternTables() {}

    /** Ages in release order: an age class holds its own characters and every earlier one. */
    static final String[] AGES = {"V1_1", "V2_0", "V2_1", "V3_0", "V3_1", "V3_2", "V4_0", "V4_1", "V5_0", "V5_1", "V5_2", "V6_0", "V6_1", "V6_2", "V6_3", "V7_0", "V8_0", "V9_0", "V10_0", "V11_0", "V12_0", "V12_1", "V13_0", "V14_0", "V15_0", "V15_1", "V16_0"};

    /** Normalized property alias, canonical name. */
    static final String PROPERTY_NAMES =
            "age=Age;ahex=ASCII_Hex_Digit;alpha=Alphabetic;alphabetic=Alphabetic;asciihexdigit=ASCII_Hex_Digit;bc"
            + "=Bidi_Class;bidic=Bidi_Control;bidiclass=Bidi_Class;bidicontrol=Bidi_Control;bidim=Bidi_Mirrored;bid"
            + "imirrored=Bidi_Mirrored;bidimirroringglyph=Bidi_Mirroring_Glyph;bidipairedbracket=Bidi_Paired_Bracke"
            + "t;bidipairedbrackettype=Bidi_Paired_Bracket_Type;blk=Block;block=Block;bmg=Bidi_Mirroring_Glyph;bpb="
            + "Bidi_Paired_Bracket;bpt=Bidi_Paired_Bracket_Type;canonicalcombiningclass=Canonical_Combining_Class;c"
            + "ased=Cased;casefolding=Case_Folding;caseignorable=Case_Ignorable;ccc=Canonical_Combining_Class;ce=Co"
            + "mposition_Exclusion;cf=Case_Folding;changeswhencasefolded=Changes_When_Casefolded;changeswhencasemap"
            + "ped=Changes_When_Casemapped;changeswhenlowercased=Changes_When_Lowercased;changeswhennfkccasefolded="
            + "Changes_When_NFKC_Casefolded;changeswhentitlecased=Changes_When_Titlecased;changeswhenuppercased=Cha"
            + "nges_When_Uppercased;ci=Case_Ignorable;cjkaccountingnumeric=kAccountingNumeric;cjkcompatibilityvaria"
            + "nt=kCompatibilityVariant;cjkiicore=kIICore;cjkirggsource=kIRG_GSource;cjkirghsource=kIRG_HSource;cjk"
            + "irgjsource=kIRG_JSource;cjkirgkpsource=kIRG_KPSource;cjkirgksource=kIRG_KSource;cjkirgmsource=kIRG_M"
            + "Source;cjkirgssource=kIRG_SSource;cjkirgtsource=kIRG_TSource;cjkirguksource=kIRG_UKSource;cjkirgusou"
            + "rce=kIRG_USource;cjkirgvsource=kIRG_VSource;cjkothernumeric=kOtherNumeric;cjkprimarynumeric=kPrimary"
            + "Numeric;cjkrsunicode=kRSUnicode;compex=Full_Composition_Exclusion;compositionexclusion=Composition_E"
            + "xclusion;cwcf=Changes_When_Casefolded;cwcm=Changes_When_Casemapped;cwkcf=Changes_When_NFKC_Casefolde"
            + "d;cwl=Changes_When_Lowercased;cwt=Changes_When_Titlecased;cwu=Changes_When_Uppercased;dash=Dash;deco"
            + "mpositionmapping=Decomposition_Mapping;decompositiontype=Decomposition_Type;defaultignorablecodepoin"
            + "t=Default_Ignorable_Code_Point;dep=Deprecated;deprecated=Deprecated;di=Default_Ignorable_Code_Point;"
            + "dia=Diacritic;diacritic=Diacritic;dm=Decomposition_Mapping;dt=Decomposition_Type;ea=East_Asian_Width"
            + ";eastasianwidth=East_Asian_Width;ebase=Emoji_Modifier_Base;ecomp=Emoji_Component;emod=Emoji_Modifier"
            + ";emoji=Emoji;emojicomponent=Emoji_Component;emojimodifier=Emoji_Modifier;emojimodifierbase=Emoji_Mod"
            + "ifier_Base;emojipresentation=Emoji_Presentation;epres=Emoji_Presentation;equideo=Equivalent_Unified_"
            + "Ideograph;equivalentunifiedideograph=Equivalent_Unified_Ideograph;expandsonnfc=Expands_On_NFC;expand"
            + "sonnfd=Expands_On_NFD;expandsonnfkc=Expands_On_NFKC;expandsonnfkd=Expands_On_NFKD;ext=Extender;exten"
            + "dedpictographic=Extended_Pictographic;extender=Extender;extpict=Extended_Pictographic;fcnfkc=FC_NFKC"
            + "_Closure;fcnfkcclosure=FC_NFKC_Closure;fullcompositionexclusion=Full_Composition_Exclusion;gc=Genera"
            + "l_Category;gcb=Grapheme_Cluster_Break;generalcategory=General_Category;graphemebase=Grapheme_Base;gr"
            + "aphemeclusterbreak=Grapheme_Cluster_Break;graphemeextend=Grapheme_Extend;graphemelink=Grapheme_Link;"
            + "grbase=Grapheme_Base;grext=Grapheme_Extend;grlink=Grapheme_Link;hangulsyllabletype=Hangul_Syllable_T"
            + "ype;hex=Hex_Digit;hexdigit=Hex_Digit;hst=Hangul_Syllable_Type;hyphen=Hyphen;idc=ID_Continue;idcompat"
            + "mathcontinue=ID_Compat_Math_Continue;idcompatmathstart=ID_Compat_Math_Start;idcontinue=ID_Continue;i"
            + "deo=Ideographic;ideographic=Ideographic;ids=ID_Start;idsb=IDS_Binary_Operator;idsbinaryoperator=IDS_"
            + "Binary_Operator;idst=IDS_Trinary_Operator;idstart=ID_Start;idstrinaryoperator=IDS_Trinary_Operator;i"
            + "dsu=IDS_Unary_Operator;idsunaryoperator=IDS_Unary_Operator;incb=Indic_Conjunct_Break;indicconjunctbr"
            + "eak=Indic_Conjunct_Break;indicpositionalcategory=Indic_Positional_Category;indicsyllabiccategory=Ind"
            + "ic_Syllabic_Category;inpc=Indic_Positional_Category;insc=Indic_Syllabic_Category;isc=ISO_Comment;jam"
            + "oshortname=Jamo_Short_Name;jg=Joining_Group;joinc=Join_Control;joincontrol=Join_Control;joininggroup"
            + "=Joining_Group;joiningtype=Joining_Type;jsn=Jamo_Short_Name;jt=Joining_Type;kaccountingnumeric=kAcco"
            + "untingNumeric;kcompatibilityvariant=kCompatibilityVariant;kehcat=kEH_Cat;kehdesc=kEH_Desc;kehhg=kEH_"
            + "HG;kehifao=kEH_IFAO;kehjsesh=kEH_JSesh;kehnomirror=kEH_NoMirror;kehnorotate=kEH_NoRotate;kiicore=kII"
            + "Core;kirggsource=kIRG_GSource;kirghsource=kIRG_HSource;kirgjsource=kIRG_JSource;kirgkpsource=kIRG_KP"
            + "Source;kirgksource=kIRG_KSource;kirgmsource=kIRG_MSource;kirgssource=kIRG_SSource;kirgtsource=kIRG_T"
            + "Source;kirguksource=kIRG_UKSource;kirgusource=kIRG_USource;kirgvsource=kIRG_VSource;kothernumeric=kO"
            + "therNumeric;kprimarynumeric=kPrimaryNumeric;krsunicode=kRSUnicode;lb=Line_Break;lc=Lowercase_Mapping"
            + ";linebreak=Line_Break;loe=Logical_Order_Exception;logicalorderexception=Logical_Order_Exception;lowe"
            + "r=Lowercase;lowercase=Lowercase;lowercasemapping=Lowercase_Mapping;math=Math;mcm=Modifier_Combining_"
            + "Mark;modifiercombiningmark=Modifier_Combining_Mark;na=Name;na1=Unicode_1_Name;name=Name;namealias=Na"
            + "me_Alias;nchar=Noncharacter_Code_Point;nfcqc=NFC_Quick_Check;nfcquickcheck=NFC_Quick_Check;nfdqc=NFD"
            + "_Quick_Check;nfdquickcheck=NFD_Quick_Check;nfkccasefold=NFKC_Casefold;nfkccf=NFKC_Casefold;nfkcqc=NF"
            + "KC_Quick_Check;nfkcquickcheck=NFKC_Quick_Check;nfkcscf=NFKC_Simple_Casefold;nfkcsimplecasefold=NFKC_"
            + "Simple_Casefold;nfkdqc=NFKD_Quick_Check;nfkdquickcheck=NFKD_Quick_Check;noncharactercodepoint=Noncha"
            + "racter_Code_Point;nt=Numeric_Type;numerictype=Numeric_Type;numericvalue=Numeric_Value;nv=Numeric_Val"
            + "ue;oalpha=Other_Alphabetic;ocomment=ISO_Comment;odi=Other_Default_Ignorable_Code_Point;ogrext=Other_"
            + "Grapheme_Extend;oidc=Other_ID_Continue;oids=Other_ID_Start;olower=Other_Lowercase;omath=Other_Math;o"
            + "theralphabetic=Other_Alphabetic;otherdefaultignorablecodepoint=Other_Default_Ignorable_Code_Point;ot"
            + "hergraphemeextend=Other_Grapheme_Extend;otheridcontinue=Other_ID_Continue;otheridstart=Other_ID_Star"
            + "t;otherlowercase=Other_Lowercase;othermath=Other_Math;otheruppercase=Other_Uppercase;oupper=Other_Up"
            + "percase;patsyn=Pattern_Syntax;patternsyntax=Pattern_Syntax;patternwhitespace=Pattern_White_Space;pat"
            + "ws=Pattern_White_Space;pcm=Prepended_Concatenation_Mark;prependedconcatenationmark=Prepended_Concate"
            + "nation_Mark;qmark=Quotation_Mark;quotationmark=Quotation_Mark;radical=Radical;regionalindicator=Regi"
            + "onal_Indicator;ri=Regional_Indicator;sb=Sentence_Break;sc=Script;scf=Simple_Case_Folding;script=Scri"
            + "pt;scriptextensions=Script_Extensions;scx=Script_Extensions;sd=Soft_Dotted;sentencebreak=Sentence_Br"
            + "eak;sentenceterminal=Sentence_Terminal;sfc=Simple_Case_Folding;simplecasefolding=Simple_Case_Folding"
            + ";simplelowercasemapping=Simple_Lowercase_Mapping;simpletitlecasemapping=Simple_Titlecase_Mapping;sim"
            + "pleuppercasemapping=Simple_Uppercase_Mapping;slc=Simple_Lowercase_Mapping;softdotted=Soft_Dotted;spa"
            + "ce=White_Space;stc=Simple_Titlecase_Mapping;sterm=Sentence_Terminal;suc=Simple_Uppercase_Mapping;tc="
            + "Titlecase_Mapping;term=Terminal_Punctuation;terminalpunctuation=Terminal_Punctuation;titlecasemappin"
            + "g=Titlecase_Mapping;uc=Uppercase_Mapping;uideo=Unified_Ideograph;unicode1name=Unicode_1_Name;unicode"
            + "radicalstroke=kRSUnicode;unifiedideograph=Unified_Ideograph;upper=Uppercase;uppercase=Uppercase;uppe"
            + "rcasemapping=Uppercase_Mapping;urs=kRSUnicode;variationselector=Variation_Selector;verticalorientati"
            + "on=Vertical_Orientation;vo=Vertical_Orientation;vs=Variation_Selector;wb=Word_Break;whitespace=White"
            + "_Space;wordbreak=Word_Break;wspace=White_Space;xidc=XID_Continue;xidcontinue=XID_Continue;xids=XID_S"
            + "tart;xidstart=XID_Start;xonfc=Expands_On_NFC;xonfd=Expands_On_NFD;xonfkc=Expands_On_NFKC;xonfkd=Expa"
            + "nds_On_NFKD";

    /** Per property that takes a value: normalized alias, canonical value. */
    static String values(String property) {
        switch (property) {
        case "Age": return
            "1.1=V1_1;10.0=V10_0;11.0=V11_0;12.0=V12_0;12.1=V12_1;13.0=V13_0;14.0=V14_0;15.0=V15_0;15.1=V15_1;16."
            + "0=V16_0;2.0=V2_0;2.1=V2_1;3.0=V3_0;3.1=V3_1;3.2=V3_2;4.0=V4_0;4.1=V4_1;5.0=V5_0;5.1=V5_1;5.2=V5_2;6."
            + "0=V6_0;6.1=V6_1;6.2=V6_2;6.3=V6_3;7.0=V7_0;8.0=V8_0;9.0=V9_0;na=Unassigned;unassigned=Unassigned;v10"
            + "0=V10_0;v11=V1_1;v110=V11_0;v120=V12_0;v121=V12_1;v130=V13_0;v140=V14_0;v150=V15_0;v151=V15_1;v160=V"
            + "16_0;v20=V2_0;v21=V2_1;v30=V3_0;v31=V3_1;v32=V3_2;v40=V4_0;v41=V4_1;v50=V5_0;v51=V5_1;v52=V5_2;v60=V"
            + "6_0;v61=V6_1;v62=V6_2;v63=V6_3;v70=V7_0;v80=V8_0;v90=V9_0";
        case "General_Category": return
            "c=Other;casedletter=Cased_Letter;cc=Control;cf=Format;closepunctuation=Close_Punctuation;cn=Unassign"
            + "ed;cntrl=Control;co=Private_Use;combiningmark=Mark;connectorpunctuation=Connector_Punctuation;contro"
            + "l=Control;cs=Surrogate;currencysymbol=Currency_Symbol;dashpunctuation=Dash_Punctuation;decimalnumber"
            + "=Decimal_Number;digit=Decimal_Number;enclosingmark=Enclosing_Mark;finalpunctuation=Final_Punctuation"
            + ";format=Format;initialpunctuation=Initial_Punctuation;l=Letter;lc=Cased_Letter;letter=Letter;lettern"
            + "umber=Letter_Number;lineseparator=Line_Separator;ll=Lowercase_Letter;lm=Modifier_Letter;lo=Other_Let"
            + "ter;lowercaseletter=Lowercase_Letter;lt=Titlecase_Letter;lu=Uppercase_Letter;m=Mark;mark=Mark;mathsy"
            + "mbol=Math_Symbol;mc=Spacing_Mark;me=Enclosing_Mark;mn=Nonspacing_Mark;modifierletter=Modifier_Letter"
            + ";modifiersymbol=Modifier_Symbol;n=Number;nd=Decimal_Number;nl=Letter_Number;no=Other_Number;nonspaci"
            + "ngmark=Nonspacing_Mark;number=Number;openpunctuation=Open_Punctuation;other=Other;otherletter=Other_"
            + "Letter;othernumber=Other_Number;otherpunctuation=Other_Punctuation;othersymbol=Other_Symbol;p=Punctu"
            + "ation;paragraphseparator=Paragraph_Separator;pc=Connector_Punctuation;pd=Dash_Punctuation;pe=Close_P"
            + "unctuation;pf=Final_Punctuation;pi=Initial_Punctuation;po=Other_Punctuation;privateuse=Private_Use;p"
            + "s=Open_Punctuation;punct=Punctuation;punctuation=Punctuation;s=Symbol;sc=Currency_Symbol;separator=S"
            + "eparator;sk=Modifier_Symbol;sm=Math_Symbol;so=Other_Symbol;spaceseparator=Space_Separator;spacingmar"
            + "k=Spacing_Mark;surrogate=Surrogate;symbol=Symbol;titlecaseletter=Titlecase_Letter;unassigned=Unassig"
            + "ned;uppercaseletter=Uppercase_Letter;z=Separator;zl=Line_Separator;zp=Paragraph_Separator;zs=Space_S"
            + "eparator";
        case "Grapheme_Cluster_Break": return
            "cn=Control;control=Control;cr=CR;eb=E_Base;ebase=E_Base;ebasegaz=E_Base_GAZ;ebg=E_Base_GAZ;em=E_Modi"
            + "fier;emodifier=E_Modifier;ex=Extend;extend=Extend;gaz=Glue_After_Zwj;glueafterzwj=Glue_After_Zwj;l=L"
            + ";lf=LF;lv=LV;lvt=LVT;other=Other;pp=Prepend;prepend=Prepend;regionalindicator=Regional_Indicator;ri="
            + "Regional_Indicator;sm=SpacingMark;spacingmark=SpacingMark;t=T;v=V;xx=Other;zwj=ZWJ";
        case "Script": return
            "adlam=Adlam;adlm=Adlam;aghb=Caucasian_Albanian;ahom=Ahom;anatolianhieroglyphs=Anatolian_Hieroglyphs;"
            + "arab=Arabic;arabic=Arabic;armenian=Armenian;armi=Imperial_Aramaic;armn=Armenian;avestan=Avestan;avst"
            + "=Avestan;bali=Balinese;balinese=Balinese;bamu=Bamum;bamum=Bamum;bass=Bassa_Vah;bassavah=Bassa_Vah;ba"
            + "tak=Batak;batk=Batak;beng=Bengali;bengali=Bengali;bhaiksuki=Bhaiksuki;bhks=Bhaiksuki;bopo=Bopomofo;b"
            + "opomofo=Bopomofo;brah=Brahmi;brahmi=Brahmi;brai=Braille;braille=Braille;bugi=Buginese;buginese=Bugin"
            + "ese;buhd=Buhid;buhid=Buhid;cakm=Chakma;canadianaboriginal=Canadian_Aboriginal;cans=Canadian_Aborigin"
            + "al;cari=Carian;carian=Carian;caucasianalbanian=Caucasian_Albanian;chakma=Chakma;cham=Cham;cher=Chero"
            + "kee;cherokee=Cherokee;chorasmian=Chorasmian;chrs=Chorasmian;common=Common;copt=Coptic;coptic=Coptic;"
            + "cpmn=Cypro_Minoan;cprt=Cypriot;cuneiform=Cuneiform;cypriot=Cypriot;cyprominoan=Cypro_Minoan;cyrillic"
            + "=Cyrillic;cyrl=Cyrillic;deseret=Deseret;deva=Devanagari;devanagari=Devanagari;diak=Dives_Akuru;dives"
            + "akuru=Dives_Akuru;dogr=Dogra;dogra=Dogra;dsrt=Deseret;dupl=Duployan;duployan=Duployan;egyp=Egyptian_"
            + "Hieroglyphs;egyptianhieroglyphs=Egyptian_Hieroglyphs;elba=Elbasan;elbasan=Elbasan;elym=Elymaic;elyma"
            + "ic=Elymaic;ethi=Ethiopic;ethiopic=Ethiopic;gara=Garay;garay=Garay;geor=Georgian;georgian=Georgian;gl"
            + "ag=Glagolitic;glagolitic=Glagolitic;gong=Gunjala_Gondi;gonm=Masaram_Gondi;goth=Gothic;gothic=Gothic;"
            + "gran=Grantha;grantha=Grantha;greek=Greek;grek=Greek;gujarati=Gujarati;gujr=Gujarati;gukh=Gurung_Khem"
            + "a;gunjalagondi=Gunjala_Gondi;gurmukhi=Gurmukhi;guru=Gurmukhi;gurungkhema=Gurung_Khema;han=Han;hang=H"
            + "angul;hangul=Hangul;hani=Han;hanifirohingya=Hanifi_Rohingya;hano=Hanunoo;hanunoo=Hanunoo;hatr=Hatran"
            + ";hatran=Hatran;hebr=Hebrew;hebrew=Hebrew;hira=Hiragana;hiragana=Hiragana;hluw=Anatolian_Hieroglyphs;"
            + "hmng=Pahawh_Hmong;hmnp=Nyiakeng_Puachue_Hmong;hrkt=Katakana_Or_Hiragana;hung=Old_Hungarian;imperiala"
            + "ramaic=Imperial_Aramaic;inherited=Inherited;inscriptionalpahlavi=Inscriptional_Pahlavi;inscriptional"
            + "parthian=Inscriptional_Parthian;ital=Old_Italic;java=Javanese;javanese=Javanese;kaithi=Kaithi;kali=K"
            + "ayah_Li;kana=Katakana;kannada=Kannada;katakana=Katakana;katakanaorhiragana=Katakana_Or_Hiragana;kawi"
            + "=Kawi;kayahli=Kayah_Li;khar=Kharoshthi;kharoshthi=Kharoshthi;khitansmallscript=Khitan_Small_Script;k"
            + "hmer=Khmer;khmr=Khmer;khoj=Khojki;khojki=Khojki;khudawadi=Khudawadi;kiratrai=Kirat_Rai;kits=Khitan_S"
            + "mall_Script;knda=Kannada;krai=Kirat_Rai;kthi=Kaithi;lana=Tai_Tham;lao=Lao;laoo=Lao;latin=Latin;latn="
            + "Latin;lepc=Lepcha;lepcha=Lepcha;limb=Limbu;limbu=Limbu;lina=Linear_A;linb=Linear_B;lineara=Linear_A;"
            + "linearb=Linear_B;lisu=Lisu;lyci=Lycian;lycian=Lycian;lydi=Lydian;lydian=Lydian;mahajani=Mahajani;mah"
            + "j=Mahajani;maka=Makasar;makasar=Makasar;malayalam=Malayalam;mand=Mandaic;mandaic=Mandaic;mani=Manich"
            + "aean;manichaean=Manichaean;marc=Marchen;marchen=Marchen;masaramgondi=Masaram_Gondi;medefaidrin=Medef"
            + "aidrin;medf=Medefaidrin;meeteimayek=Meetei_Mayek;mend=Mende_Kikakui;mendekikakui=Mende_Kikakui;merc="
            + "Meroitic_Cursive;mero=Meroitic_Hieroglyphs;meroiticcursive=Meroitic_Cursive;meroitichieroglyphs=Mero"
            + "itic_Hieroglyphs;miao=Miao;mlym=Malayalam;modi=Modi;mong=Mongolian;mongolian=Mongolian;mro=Mro;mroo="
            + "Mro;mtei=Meetei_Mayek;mult=Multani;multani=Multani;myanmar=Myanmar;mymr=Myanmar;nabataean=Nabataean;"
            + "nagm=Nag_Mundari;nagmundari=Nag_Mundari;nand=Nandinagari;nandinagari=Nandinagari;narb=Old_North_Arab"
            + "ian;nbat=Nabataean;newa=Newa;newtailue=New_Tai_Lue;nko=Nko;nkoo=Nko;nshu=Nushu;nushu=Nushu;nyiakengp"
            + "uachuehmong=Nyiakeng_Puachue_Hmong;ogam=Ogham;ogham=Ogham;olchiki=Ol_Chiki;olck=Ol_Chiki;oldhungaria"
            + "n=Old_Hungarian;olditalic=Old_Italic;oldnortharabian=Old_North_Arabian;oldpermic=Old_Permic;oldpersi"
            + "an=Old_Persian;oldsogdian=Old_Sogdian;oldsoutharabian=Old_South_Arabian;oldturkic=Old_Turkic;olduygh"
            + "ur=Old_Uyghur;olonal=Ol_Onal;onao=Ol_Onal;oriya=Oriya;orkh=Old_Turkic;orya=Oriya;osage=Osage;osge=Os"
            + "age;osma=Osmanya;osmanya=Osmanya;ougr=Old_Uyghur;pahawhhmong=Pahawh_Hmong;palm=Palmyrene;palmyrene=P"
            + "almyrene;pauc=Pau_Cin_Hau;paucinhau=Pau_Cin_Hau;perm=Old_Permic;phag=Phags_Pa;phagspa=Phags_Pa;phli="
            + "Inscriptional_Pahlavi;phlp=Psalter_Pahlavi;phnx=Phoenician;phoenician=Phoenician;plrd=Miao;prti=Insc"
            + "riptional_Parthian;psalterpahlavi=Psalter_Pahlavi;qaac=Coptic;qaai=Inherited;rejang=Rejang;rjng=Reja"
            + "ng;rohg=Hanifi_Rohingya;runic=Runic;runr=Runic;samaritan=Samaritan;samr=Samaritan;sarb=Old_South_Ara"
            + "bian;saur=Saurashtra;saurashtra=Saurashtra;sgnw=SignWriting;sharada=Sharada;shavian=Shavian;shaw=Sha"
            + "vian;shrd=Sharada;sidd=Siddham;siddham=Siddham;signwriting=SignWriting;sind=Khudawadi;sinh=Sinhala;s"
            + "inhala=Sinhala;sogd=Sogdian;sogdian=Sogdian;sogo=Old_Sogdian;sora=Sora_Sompeng;sorasompeng=Sora_Somp"
            + "eng;soyo=Soyombo;soyombo=Soyombo;sund=Sundanese;sundanese=Sundanese;sunu=Sunuwar;sunuwar=Sunuwar;syl"
            + "o=Syloti_Nagri;sylotinagri=Syloti_Nagri;syrc=Syriac;syriac=Syriac;tagalog=Tagalog;tagb=Tagbanwa;tagb"
            + "anwa=Tagbanwa;taile=Tai_Le;taitham=Tai_Tham;taiviet=Tai_Viet;takr=Takri;takri=Takri;tale=Tai_Le;talu"
            + "=New_Tai_Lue;tamil=Tamil;taml=Tamil;tang=Tangut;tangsa=Tangsa;tangut=Tangut;tavt=Tai_Viet;telu=Telug"
            + "u;telugu=Telugu;tfng=Tifinagh;tglg=Tagalog;thaa=Thaana;thaana=Thaana;thai=Thai;tibetan=Tibetan;tibt="
            + "Tibetan;tifinagh=Tifinagh;tirh=Tirhuta;tirhuta=Tirhuta;tnsa=Tangsa;todhri=Todhri;todr=Todhri;toto=To"
            + "to;tulutigalari=Tulu_Tigalari;tutg=Tulu_Tigalari;ugar=Ugaritic;ugaritic=Ugaritic;unknown=Unknown;vai"
            + "=Vai;vaii=Vai;vith=Vithkuqi;vithkuqi=Vithkuqi;wancho=Wancho;wara=Warang_Citi;warangciti=Warang_Citi;"
            + "wcho=Wancho;xpeo=Old_Persian;xsux=Cuneiform;yezi=Yezidi;yezidi=Yezidi;yi=Yi;yiii=Yi;zanabazarsquare="
            + "Zanabazar_Square;zanb=Zanabazar_Square;zinh=Inherited;zyyy=Common;zzzz=Unknown";
        case "Script_Extensions": return
            "adlam=Adlam;adlm=Adlam;aghb=Caucasian_Albanian;ahom=Ahom;anatolianhieroglyphs=Anatolian_Hieroglyphs;"
            + "arab=Arabic;arabic=Arabic;armenian=Armenian;armi=Imperial_Aramaic;armn=Armenian;avestan=Avestan;avst"
            + "=Avestan;bali=Balinese;balinese=Balinese;bamu=Bamum;bamum=Bamum;bass=Bassa_Vah;bassavah=Bassa_Vah;ba"
            + "tak=Batak;batk=Batak;beng=Bengali;bengali=Bengali;bhaiksuki=Bhaiksuki;bhks=Bhaiksuki;bopo=Bopomofo;b"
            + "opomofo=Bopomofo;brah=Brahmi;brahmi=Brahmi;brai=Braille;braille=Braille;bugi=Buginese;buginese=Bugin"
            + "ese;buhd=Buhid;buhid=Buhid;cakm=Chakma;canadianaboriginal=Canadian_Aboriginal;cans=Canadian_Aborigin"
            + "al;cari=Carian;carian=Carian;caucasianalbanian=Caucasian_Albanian;chakma=Chakma;cham=Cham;cher=Chero"
            + "kee;cherokee=Cherokee;chorasmian=Chorasmian;chrs=Chorasmian;common=Common;copt=Coptic;coptic=Coptic;"
            + "cpmn=Cypro_Minoan;cprt=Cypriot;cuneiform=Cuneiform;cypriot=Cypriot;cyprominoan=Cypro_Minoan;cyrillic"
            + "=Cyrillic;cyrl=Cyrillic;deseret=Deseret;deva=Devanagari;devanagari=Devanagari;diak=Dives_Akuru;dives"
            + "akuru=Dives_Akuru;dogr=Dogra;dogra=Dogra;dsrt=Deseret;dupl=Duployan;duployan=Duployan;egyp=Egyptian_"
            + "Hieroglyphs;egyptianhieroglyphs=Egyptian_Hieroglyphs;elba=Elbasan;elbasan=Elbasan;elym=Elymaic;elyma"
            + "ic=Elymaic;ethi=Ethiopic;ethiopic=Ethiopic;gara=Garay;garay=Garay;geor=Georgian;georgian=Georgian;gl"
            + "ag=Glagolitic;glagolitic=Glagolitic;gong=Gunjala_Gondi;gonm=Masaram_Gondi;goth=Gothic;gothic=Gothic;"
            + "gran=Grantha;grantha=Grantha;greek=Greek;grek=Greek;gujarati=Gujarati;gujr=Gujarati;gukh=Gurung_Khem"
            + "a;gunjalagondi=Gunjala_Gondi;gurmukhi=Gurmukhi;guru=Gurmukhi;gurungkhema=Gurung_Khema;han=Han;hang=H"
            + "angul;hangul=Hangul;hani=Han;hanifirohingya=Hanifi_Rohingya;hano=Hanunoo;hanunoo=Hanunoo;hatr=Hatran"
            + ";hatran=Hatran;hebr=Hebrew;hebrew=Hebrew;hira=Hiragana;hiragana=Hiragana;hluw=Anatolian_Hieroglyphs;"
            + "hmng=Pahawh_Hmong;hmnp=Nyiakeng_Puachue_Hmong;hrkt=Katakana_Or_Hiragana;hung=Old_Hungarian;imperiala"
            + "ramaic=Imperial_Aramaic;inherited=Inherited;inscriptionalpahlavi=Inscriptional_Pahlavi;inscriptional"
            + "parthian=Inscriptional_Parthian;ital=Old_Italic;java=Javanese;javanese=Javanese;kaithi=Kaithi;kali=K"
            + "ayah_Li;kana=Katakana;kannada=Kannada;katakana=Katakana;katakanaorhiragana=Katakana_Or_Hiragana;kawi"
            + "=Kawi;kayahli=Kayah_Li;khar=Kharoshthi;kharoshthi=Kharoshthi;khitansmallscript=Khitan_Small_Script;k"
            + "hmer=Khmer;khmr=Khmer;khoj=Khojki;khojki=Khojki;khudawadi=Khudawadi;kiratrai=Kirat_Rai;kits=Khitan_S"
            + "mall_Script;knda=Kannada;krai=Kirat_Rai;kthi=Kaithi;lana=Tai_Tham;lao=Lao;laoo=Lao;latin=Latin;latn="
            + "Latin;lepc=Lepcha;lepcha=Lepcha;limb=Limbu;limbu=Limbu;lina=Linear_A;linb=Linear_B;lineara=Linear_A;"
            + "linearb=Linear_B;lisu=Lisu;lyci=Lycian;lycian=Lycian;lydi=Lydian;lydian=Lydian;mahajani=Mahajani;mah"
            + "j=Mahajani;maka=Makasar;makasar=Makasar;malayalam=Malayalam;mand=Mandaic;mandaic=Mandaic;mani=Manich"
            + "aean;manichaean=Manichaean;marc=Marchen;marchen=Marchen;masaramgondi=Masaram_Gondi;medefaidrin=Medef"
            + "aidrin;medf=Medefaidrin;meeteimayek=Meetei_Mayek;mend=Mende_Kikakui;mendekikakui=Mende_Kikakui;merc="
            + "Meroitic_Cursive;mero=Meroitic_Hieroglyphs;meroiticcursive=Meroitic_Cursive;meroitichieroglyphs=Mero"
            + "itic_Hieroglyphs;miao=Miao;mlym=Malayalam;modi=Modi;mong=Mongolian;mongolian=Mongolian;mro=Mro;mroo="
            + "Mro;mtei=Meetei_Mayek;mult=Multani;multani=Multani;myanmar=Myanmar;mymr=Myanmar;nabataean=Nabataean;"
            + "nagm=Nag_Mundari;nagmundari=Nag_Mundari;nand=Nandinagari;nandinagari=Nandinagari;narb=Old_North_Arab"
            + "ian;nbat=Nabataean;newa=Newa;newtailue=New_Tai_Lue;nko=Nko;nkoo=Nko;nshu=Nushu;nushu=Nushu;nyiakengp"
            + "uachuehmong=Nyiakeng_Puachue_Hmong;ogam=Ogham;ogham=Ogham;olchiki=Ol_Chiki;olck=Ol_Chiki;oldhungaria"
            + "n=Old_Hungarian;olditalic=Old_Italic;oldnortharabian=Old_North_Arabian;oldpermic=Old_Permic;oldpersi"
            + "an=Old_Persian;oldsogdian=Old_Sogdian;oldsoutharabian=Old_South_Arabian;oldturkic=Old_Turkic;olduygh"
            + "ur=Old_Uyghur;olonal=Ol_Onal;onao=Ol_Onal;oriya=Oriya;orkh=Old_Turkic;orya=Oriya;osage=Osage;osge=Os"
            + "age;osma=Osmanya;osmanya=Osmanya;ougr=Old_Uyghur;pahawhhmong=Pahawh_Hmong;palm=Palmyrene;palmyrene=P"
            + "almyrene;pauc=Pau_Cin_Hau;paucinhau=Pau_Cin_Hau;perm=Old_Permic;phag=Phags_Pa;phagspa=Phags_Pa;phli="
            + "Inscriptional_Pahlavi;phlp=Psalter_Pahlavi;phnx=Phoenician;phoenician=Phoenician;plrd=Miao;prti=Insc"
            + "riptional_Parthian;psalterpahlavi=Psalter_Pahlavi;qaac=Coptic;qaai=Inherited;rejang=Rejang;rjng=Reja"
            + "ng;rohg=Hanifi_Rohingya;runic=Runic;runr=Runic;samaritan=Samaritan;samr=Samaritan;sarb=Old_South_Ara"
            + "bian;saur=Saurashtra;saurashtra=Saurashtra;sgnw=SignWriting;sharada=Sharada;shavian=Shavian;shaw=Sha"
            + "vian;shrd=Sharada;sidd=Siddham;siddham=Siddham;signwriting=SignWriting;sind=Khudawadi;sinh=Sinhala;s"
            + "inhala=Sinhala;sogd=Sogdian;sogdian=Sogdian;sogo=Old_Sogdian;sora=Sora_Sompeng;sorasompeng=Sora_Somp"
            + "eng;soyo=Soyombo;soyombo=Soyombo;sund=Sundanese;sundanese=Sundanese;sunu=Sunuwar;sunuwar=Sunuwar;syl"
            + "o=Syloti_Nagri;sylotinagri=Syloti_Nagri;syrc=Syriac;syriac=Syriac;tagalog=Tagalog;tagb=Tagbanwa;tagb"
            + "anwa=Tagbanwa;taile=Tai_Le;taitham=Tai_Tham;taiviet=Tai_Viet;takr=Takri;takri=Takri;tale=Tai_Le;talu"
            + "=New_Tai_Lue;tamil=Tamil;taml=Tamil;tang=Tangut;tangsa=Tangsa;tangut=Tangut;tavt=Tai_Viet;telu=Telug"
            + "u;telugu=Telugu;tfng=Tifinagh;tglg=Tagalog;thaa=Thaana;thaana=Thaana;thai=Thai;tibetan=Tibetan;tibt="
            + "Tibetan;tifinagh=Tifinagh;tirh=Tirhuta;tirhuta=Tirhuta;tnsa=Tangsa;todhri=Todhri;todr=Todhri;toto=To"
            + "to;tulutigalari=Tulu_Tigalari;tutg=Tulu_Tigalari;ugar=Ugaritic;ugaritic=Ugaritic;unknown=Unknown;vai"
            + "=Vai;vaii=Vai;vith=Vithkuqi;vithkuqi=Vithkuqi;wancho=Wancho;wara=Warang_Citi;warangciti=Warang_Citi;"
            + "wcho=Wancho;xpeo=Old_Persian;xsux=Cuneiform;yezi=Yezidi;yezidi=Yezidi;yi=Yi;yiii=Yi;zanabazarsquare="
            + "Zanabazar_Square;zanb=Zanabazar_Square;zinh=Inherited;zyyy=Common;zzzz=Unknown";
        case "Sentence_Break": return
            "at=ATerm;aterm=ATerm;cl=Close;close=Close;cr=CR;ex=Extend;extend=Extend;fo=Format;format=Format;le=O"
            + "Letter;lf=LF;lo=Lower;lower=Lower;nu=Numeric;numeric=Numeric;oletter=OLetter;other=Other;sc=SContinu"
            + "e;scontinue=SContinue;se=Sep;sep=Sep;sp=Sp;st=STerm;sterm=STerm;up=Upper;upper=Upper;xx=Other";
        case "Word_Break": return
            "aletter=ALetter;cr=CR;doublequote=Double_Quote;dq=Double_Quote;eb=E_Base;ebase=E_Base;ebasegaz=E_Bas"
            + "e_GAZ;ebg=E_Base_GAZ;em=E_Modifier;emodifier=E_Modifier;ex=ExtendNumLet;extend=Extend;extendnumlet=E"
            + "xtendNumLet;fo=Format;format=Format;gaz=Glue_After_Zwj;glueafterzwj=Glue_After_Zwj;hebrewletter=Hebr"
            + "ew_Letter;hl=Hebrew_Letter;ka=Katakana;katakana=Katakana;le=ALetter;lf=LF;mb=MidNumLet;midletter=Mid"
            + "Letter;midnum=MidNum;midnumlet=MidNumLet;ml=MidLetter;mn=MidNum;newline=Newline;nl=Newline;nu=Numeri"
            + "c;numeric=Numeric;other=Other;regionalindicator=Regional_Indicator;ri=Regional_Indicator;singlequote"
            + "=Single_Quote;sq=Single_Quote;wsegspace=WSegSpace;xx=Other;zwj=ZWJ";
        default: return null;
        }
    }

    /** Simple case folding: a scalar, then the others of its orbit (hex), entries in scalar order. */
    static final String FOLD =
            "41,61;42,62;43,63;44,64;45,65;46,66;47,67;48,68;49,69;4a,6a;4b,6b,212a;4c,6c;4d,6d;4e,6e;4f,6f;50,70"
            + ";51,71;52,72;53,73,17f;54,74;55,75;56,76;57,77;58,78;59,79;5a,7a;61,41;62,42;63,43;64,44;65,45;66,46"
            + ";67,47;68,48;69,49;6a,4a;6b,4b,212a;6c,4c;6d,4d;6e,4e;6f,4f;70,50;71,51;72,52;73,53,17f;74,54;75,55;"
            + "76,56;77,57;78,58;79,59;7a,5a;b5,39c,3bc;c0,e0;c1,e1;c2,e2;c3,e3;c4,e4;c5,e5,212b;c6,e6;c7,e7;c8,e8;"
            + "c9,e9;ca,ea;cb,eb;cc,ec;cd,ed;ce,ee;cf,ef;d0,f0;d1,f1;d2,f2;d3,f3;d4,f4;d5,f5;d6,f6;d8,f8;d9,f9;da,f"
            + "a;db,fb;dc,fc;dd,fd;de,fe;df,1e9e;e0,c0;e1,c1;e2,c2;e3,c3;e4,c4;e5,c5,212b;e6,c6;e7,c7;e8,c8;e9,c9;e"
            + "a,ca;eb,cb;ec,cc;ed,cd;ee,ce;ef,cf;f0,d0;f1,d1;f2,d2;f3,d3;f4,d4;f5,d5;f6,d6;f8,d8;f9,d9;fa,da;fb,db"
            + ";fc,dc;fd,dd;fe,de;ff,178;100,101;101,100;102,103;103,102;104,105;105,104;106,107;107,106;108,109;10"
            + "9,108;10a,10b;10b,10a;10c,10d;10d,10c;10e,10f;10f,10e;110,111;111,110;112,113;113,112;114,115;115,11"
            + "4;116,117;117,116;118,119;119,118;11a,11b;11b,11a;11c,11d;11d,11c;11e,11f;11f,11e;120,121;121,120;12"
            + "2,123;123,122;124,125;125,124;126,127;127,126;128,129;129,128;12a,12b;12b,12a;12c,12d;12d,12c;12e,12"
            + "f;12f,12e;132,133;133,132;134,135;135,134;136,137;137,136;139,13a;13a,139;13b,13c;13c,13b;13d,13e;13"
            + "e,13d;13f,140;140,13f;141,142;142,141;143,144;144,143;145,146;146,145;147,148;148,147;14a,14b;14b,14"
            + "a;14c,14d;14d,14c;14e,14f;14f,14e;150,151;151,150;152,153;153,152;154,155;155,154;156,157;157,156;15"
            + "8,159;159,158;15a,15b;15b,15a;15c,15d;15d,15c;15e,15f;15f,15e;160,161;161,160;162,163;163,162;164,16"
            + "5;165,164;166,167;167,166;168,169;169,168;16a,16b;16b,16a;16c,16d;16d,16c;16e,16f;16f,16e;170,171;17"
            + "1,170;172,173;173,172;174,175;175,174;176,177;177,176;178,ff;179,17a;17a,179;17b,17c;17c,17b;17d,17e"
            + ";17e,17d;17f,53,73;180,243;181,253;182,183;183,182;184,185;185,184;186,254;187,188;188,187;189,256;1"
            + "8a,257;18b,18c;18c,18b;18e,1dd;18f,259;190,25b;191,192;192,191;193,260;194,263;195,1f6;196,269;197,2"
            + "68;198,199;199,198;19a,23d;19b,a7dc;19c,26f;19d,272;19e,220;19f,275;1a0,1a1;1a1,1a0;1a2,1a3;1a3,1a2;"
            + "1a4,1a5;1a5,1a4;1a6,280;1a7,1a8;1a8,1a7;1a9,283;1ac,1ad;1ad,1ac;1ae,288;1af,1b0;1b0,1af;1b1,28a;1b2,"
            + "28b;1b3,1b4;1b4,1b3;1b5,1b6;1b6,1b5;1b7,292;1b8,1b9;1b9,1b8;1bc,1bd;1bd,1bc;1bf,1f7;1c4,1c5,1c6;1c5,"
            + "1c4,1c6;1c6,1c4,1c5;1c7,1c8,1c9;1c8,1c7,1c9;1c9,1c7,1c8;1ca,1cb,1cc;1cb,1ca,1cc;1cc,1ca,1cb;1cd,1ce;"
            + "1ce,1cd;1cf,1d0;1d0,1cf;1d1,1d2;1d2,1d1;1d3,1d4;1d4,1d3;1d5,1d6;1d6,1d5;1d7,1d8;1d8,1d7;1d9,1da;1da,"
            + "1d9;1db,1dc;1dc,1db;1dd,18e;1de,1df;1df,1de;1e0,1e1;1e1,1e0;1e2,1e3;1e3,1e2;1e4,1e5;1e5,1e4;1e6,1e7;"
            + "1e7,1e6;1e8,1e9;1e9,1e8;1ea,1eb;1eb,1ea;1ec,1ed;1ed,1ec;1ee,1ef;1ef,1ee;1f1,1f2,1f3;1f2,1f1,1f3;1f3,"
            + "1f1,1f2;1f4,1f5;1f5,1f4;1f6,195;1f7,1bf;1f8,1f9;1f9,1f8;1fa,1fb;1fb,1fa;1fc,1fd;1fd,1fc;1fe,1ff;1ff,"
            + "1fe;200,201;201,200;202,203;203,202;204,205;205,204;206,207;207,206;208,209;209,208;20a,20b;20b,20a;"
            + "20c,20d;20d,20c;20e,20f;20f,20e;210,211;211,210;212,213;213,212;214,215;215,214;216,217;217,216;218,"
            + "219;219,218;21a,21b;21b,21a;21c,21d;21d,21c;21e,21f;21f,21e;220,19e;222,223;223,222;224,225;225,224;"
            + "226,227;227,226;228,229;229,228;22a,22b;22b,22a;22c,22d;22d,22c;22e,22f;22f,22e;230,231;231,230;232,"
            + "233;233,232;23a,2c65;23b,23c;23c,23b;23d,19a;23e,2c66;23f,2c7e;240,2c7f;241,242;242,241;243,180;244,"
            + "289;245,28c;246,247;247,246;248,249;249,248;24a,24b;24b,24a;24c,24d;24d,24c;24e,24f;24f,24e;250,2c6f"
            + ";251,2c6d;252,2c70;253,181;254,186;256,189;257,18a;259,18f;25b,190;25c,a7ab;260,193;261,a7ac;263,194"
            + ";264,a7cb;265,a78d;266,a7aa;268,197;269,196;26a,a7ae;26b,2c62;26c,a7ad;26f,19c;271,2c6e;272,19d;275,"
            + "19f;27d,2c64;280,1a6;282,a7c5;283,1a9;287,a7b1;288,1ae;289,244;28a,1b1;28b,1b2;28c,245;292,1b7;29d,a"
            + "7b2;29e,a7b0;345,399,3b9,1fbe;370,371;371,370;372,373;373,372;376,377;377,376;37b,3fd;37c,3fe;37d,3f"
            + "f;37f,3f3;386,3ac;388,3ad;389,3ae;38a,3af;38c,3cc;38e,3cd;38f,3ce;390,1fd3;391,3b1;392,3b2,3d0;393,3"
            + "b3;394,3b4;395,3b5,3f5;396,3b6;397,3b7;398,3b8,3d1,3f4;399,345,3b9,1fbe;39a,3ba,3f0;39b,3bb;39c,b5,3"
            + "bc;39d,3bd;39e,3be;39f,3bf;3a0,3c0,3d6;3a1,3c1,3f1;3a3,3c2,3c3;3a4,3c4;3a5,3c5;3a6,3c6,3d5;3a7,3c7;3"
            + "a8,3c8;3a9,3c9,2126;3aa,3ca;3ab,3cb;3ac,386;3ad,388;3ae,389;3af,38a;3b0,1fe3;3b1,391;3b2,392,3d0;3b3"
            + ",393;3b4,394;3b5,395,3f5;3b6,396;3b7,397;3b8,398,3d1,3f4;3b9,345,399,1fbe;3ba,39a,3f0;3bb,39b;3bc,b5"
            + ",39c;3bd,39d;3be,39e;3bf,39f;3c0,3a0,3d6;3c1,3a1,3f1;3c2,3a3,3c3;3c3,3a3,3c2;3c4,3a4;3c5,3a5;3c6,3a6"
            + ",3d5;3c7,3a7;3c8,3a8;3c9,3a9,2126;3ca,3aa;3cb,3ab;3cc,38c;3cd,38e;3ce,38f;3cf,3d7;3d0,392,3b2;3d1,39"
            + "8,3b8,3f4;3d5,3a6,3c6;3d6,3a0,3c0;3d7,3cf;3d8,3d9;3d9,3d8;3da,3db;3db,3da;3dc,3dd;3dd,3dc;3de,3df;3d"
            + "f,3de;3e0,3e1;3e1,3e0;3e2,3e3;3e3,3e2;3e4,3e5;3e5,3e4;3e6,3e7;3e7,3e6;3e8,3e9;3e9,3e8;3ea,3eb;3eb,3e"
            + "a;3ec,3ed;3ed,3ec;3ee,3ef;3ef,3ee;3f0,39a,3ba;3f1,3a1,3c1;3f2,3f9;3f3,37f;3f4,398,3b8,3d1;3f5,395,3b"
            + "5;3f7,3f8;3f8,3f7;3f9,3f2;3fa,3fb;3fb,3fa;3fd,37b;3fe,37c;3ff,37d;400,450;401,451;402,452;403,453;40"
            + "4,454;405,455;406,456;407,457;408,458;409,459;40a,45a;40b,45b;40c,45c;40d,45d;40e,45e;40f,45f;410,43"
            + "0;411,431;412,432,1c80;413,433;414,434,1c81;415,435;416,436;417,437;418,438;419,439;41a,43a;41b,43b;"
            + "41c,43c;41d,43d;41e,43e,1c82;41f,43f;420,440;421,441,1c83;422,442,1c84,1c85;423,443;424,444;425,445;"
            + "426,446;427,447;428,448;429,449;42a,44a,1c86;42b,44b;42c,44c;42d,44d;42e,44e;42f,44f;430,410;431,411"
            + ";432,412,1c80;433,413;434,414,1c81;435,415;436,416;437,417;438,418;439,419;43a,41a;43b,41b;43c,41c;4"
            + "3d,41d;43e,41e,1c82;43f,41f;440,420;441,421,1c83;442,422,1c84,1c85;443,423;444,424;445,425;446,426;4"
            + "47,427;448,428;449,429;44a,42a,1c86;44b,42b;44c,42c;44d,42d;44e,42e;44f,42f;450,400;451,401;452,402;"
            + "453,403;454,404;455,405;456,406;457,407;458,408;459,409;45a,40a;45b,40b;45c,40c;45d,40d;45e,40e;45f,"
            + "40f;460,461;461,460;462,463,1c87;463,462,1c87;464,465;465,464;466,467;467,466;468,469;469,468;46a,46"
            + "b;46b,46a;46c,46d;46d,46c;46e,46f;46f,46e;470,471;471,470;472,473;473,472;474,475;475,474;476,477;47"
            + "7,476;478,479;479,478;47a,47b;47b,47a;47c,47d;47d,47c;47e,47f;47f,47e;480,481;481,480;48a,48b;48b,48"
            + "a;48c,48d;48d,48c;48e,48f;48f,48e;490,491;491,490;492,493;493,492;494,495;495,494;496,497;497,496;49"
            + "8,499;499,498;49a,49b;49b,49a;49c,49d;49d,49c;49e,49f;49f,49e;4a0,4a1;4a1,4a0;4a2,4a3;4a3,4a2;4a4,4a"
            + "5;4a5,4a4;4a6,4a7;4a7,4a6;4a8,4a9;4a9,4a8;4aa,4ab;4ab,4aa;4ac,4ad;4ad,4ac;4ae,4af;4af,4ae;4b0,4b1;4b"
            + "1,4b0;4b2,4b3;4b3,4b2;4b4,4b5;4b5,4b4;4b6,4b7;4b7,4b6;4b8,4b9;4b9,4b8;4ba,4bb;4bb,4ba;4bc,4bd;4bd,4b"
            + "c;4be,4bf;4bf,4be;4c0,4cf;4c1,4c2;4c2,4c1;4c3,4c4;4c4,4c3;4c5,4c6;4c6,4c5;4c7,4c8;4c8,4c7;4c9,4ca;4c"
            + "a,4c9;4cb,4cc;4cc,4cb;4cd,4ce;4ce,4cd;4cf,4c0;4d0,4d1;4d1,4d0;4d2,4d3;4d3,4d2;4d4,4d5;4d5,4d4;4d6,4d"
            + "7;4d7,4d6;4d8,4d9;4d9,4d8;4da,4db;4db,4da;4dc,4dd;4dd,4dc;4de,4df;4df,4de;4e0,4e1;4e1,4e0;4e2,4e3;4e"
            + "3,4e2;4e4,4e5;4e5,4e4;4e6,4e7;4e7,4e6;4e8,4e9;4e9,4e8;4ea,4eb;4eb,4ea;4ec,4ed;4ed,4ec;4ee,4ef;4ef,4e"
            + "e;4f0,4f1;4f1,4f0;4f2,4f3;4f3,4f2;4f4,4f5;4f5,4f4;4f6,4f7;4f7,4f6;4f8,4f9;4f9,4f8;4fa,4fb;4fb,4fa;4f"
            + "c,4fd;4fd,4fc;4fe,4ff;4ff,4fe;500,501;501,500;502,503;503,502;504,505;505,504;506,507;507,506;508,50"
            + "9;509,508;50a,50b;50b,50a;50c,50d;50d,50c;50e,50f;50f,50e;510,511;511,510;512,513;513,512;514,515;51"
            + "5,514;516,517;517,516;518,519;519,518;51a,51b;51b,51a;51c,51d;51d,51c;51e,51f;51f,51e;520,521;521,52"
            + "0;522,523;523,522;524,525;525,524;526,527;527,526;528,529;529,528;52a,52b;52b,52a;52c,52d;52d,52c;52"
            + "e,52f;52f,52e;531,561;532,562;533,563;534,564;535,565;536,566;537,567;538,568;539,569;53a,56a;53b,56"
            + "b;53c,56c;53d,56d;53e,56e;53f,56f;540,570;541,571;542,572;543,573;544,574;545,575;546,576;547,577;54"
            + "8,578;549,579;54a,57a;54b,57b;54c,57c;54d,57d;54e,57e;54f,57f;550,580;551,581;552,582;553,583;554,58"
            + "4;555,585;556,586;561,531;562,532;563,533;564,534;565,535;566,536;567,537;568,538;569,539;56a,53a;56"
            + "b,53b;56c,53c;56d,53d;56e,53e;56f,53f;570,540;571,541;572,542;573,543;574,544;575,545;576,546;577,54"
            + "7;578,548;579,549;57a,54a;57b,54b;57c,54c;57d,54d;57e,54e;57f,54f;580,550;581,551;582,552;583,553;58"
            + "4,554;585,555;586,556;10a0,2d00;10a1,2d01;10a2,2d02;10a3,2d03;10a4,2d04;10a5,2d05;10a6,2d06;10a7,2d0"
            + "7;10a8,2d08;10a9,2d09;10aa,2d0a;10ab,2d0b;10ac,2d0c;10ad,2d0d;10ae,2d0e;10af,2d0f;10b0,2d10;10b1,2d1"
            + "1;10b2,2d12;10b3,2d13;10b4,2d14;10b5,2d15;10b6,2d16;10b7,2d17;10b8,2d18;10b9,2d19;10ba,2d1a;10bb,2d1"
            + "b;10bc,2d1c;10bd,2d1d;10be,2d1e;10bf,2d1f;10c0,2d20;10c1,2d21;10c2,2d22;10c3,2d23;10c4,2d24;10c5,2d2"
            + "5;10c7,2d27;10cd,2d2d;10d0,1c90;10d1,1c91;10d2,1c92;10d3,1c93;10d4,1c94;10d5,1c95;10d6,1c96;10d7,1c9"
            + "7;10d8,1c98;10d9,1c99;10da,1c9a;10db,1c9b;10dc,1c9c;10dd,1c9d;10de,1c9e;10df,1c9f;10e0,1ca0;10e1,1ca"
            + "1;10e2,1ca2;10e3,1ca3;10e4,1ca4;10e5,1ca5;10e6,1ca6;10e7,1ca7;10e8,1ca8;10e9,1ca9;10ea,1caa;10eb,1ca"
            + "b;10ec,1cac;10ed,1cad;10ee,1cae;10ef,1caf;10f0,1cb0;10f1,1cb1;10f2,1cb2;10f3,1cb3;10f4,1cb4;10f5,1cb"
            + "5;10f6,1cb6;10f7,1cb7;10f8,1cb8;10f9,1cb9;10fa,1cba;10fd,1cbd;10fe,1cbe;10ff,1cbf;13a0,ab70;13a1,ab7"
            + "1;13a2,ab72;13a3,ab73;13a4,ab74;13a5,ab75;13a6,ab76;13a7,ab77;13a8,ab78;13a9,ab79;13aa,ab7a;13ab,ab7"
            + "b;13ac,ab7c;13ad,ab7d;13ae,ab7e;13af,ab7f;13b0,ab80;13b1,ab81;13b2,ab82;13b3,ab83;13b4,ab84;13b5,ab8"
            + "5;13b6,ab86;13b7,ab87;13b8,ab88;13b9,ab89;13ba,ab8a;13bb,ab8b;13bc,ab8c;13bd,ab8d;13be,ab8e;13bf,ab8"
            + "f;13c0,ab90;13c1,ab91;13c2,ab92;13c3,ab93;13c4,ab94;13c5,ab95;13c6,ab96;13c7,ab97;13c8,ab98;13c9,ab9"
            + "9;13ca,ab9a;13cb,ab9b;13cc,ab9c;13cd,ab9d;13ce,ab9e;13cf,ab9f;13d0,aba0;13d1,aba1;13d2,aba2;13d3,aba"
            + "3;13d4,aba4;13d5,aba5;13d6,aba6;13d7,aba7;13d8,aba8;13d9,aba9;13da,abaa;13db,abab;13dc,abac;13dd,aba"
            + "d;13de,abae;13df,abaf;13e0,abb0;13e1,abb1;13e2,abb2;13e3,abb3;13e4,abb4;13e5,abb5;13e6,abb6;13e7,abb"
            + "7;13e8,abb8;13e9,abb9;13ea,abba;13eb,abbb;13ec,abbc;13ed,abbd;13ee,abbe;13ef,abbf;13f0,13f8;13f1,13f"
            + "9;13f2,13fa;13f3,13fb;13f4,13fc;13f5,13fd;13f8,13f0;13f9,13f1;13fa,13f2;13fb,13f3;13fc,13f4;13fd,13f"
            + "5;1c80,412,432;1c81,414,434;1c82,41e,43e;1c83,421,441;1c84,422,442,1c85;1c85,422,442,1c84;1c86,42a,4"
            + "4a;1c87,462,463;1c88,a64a,a64b;1c89,1c8a;1c8a,1c89;1c90,10d0;1c91,10d1;1c92,10d2;1c93,10d3;1c94,10d4"
            + ";1c95,10d5;1c96,10d6;1c97,10d7;1c98,10d8;1c99,10d9;1c9a,10da;1c9b,10db;1c9c,10dc;1c9d,10dd;1c9e,10de"
            + ";1c9f,10df;1ca0,10e0;1ca1,10e1;1ca2,10e2;1ca3,10e3;1ca4,10e4;1ca5,10e5;1ca6,10e6;1ca7,10e7;1ca8,10e8"
            + ";1ca9,10e9;1caa,10ea;1cab,10eb;1cac,10ec;1cad,10ed;1cae,10ee;1caf,10ef;1cb0,10f0;1cb1,10f1;1cb2,10f2"
            + ";1cb3,10f3;1cb4,10f4;1cb5,10f5;1cb6,10f6;1cb7,10f7;1cb8,10f8;1cb9,10f9;1cba,10fa;1cbd,10fd;1cbe,10fe"
            + ";1cbf,10ff;1d79,a77d;1d7d,2c63;1d8e,a7c6;1e00,1e01;1e01,1e00;1e02,1e03;1e03,1e02;1e04,1e05;1e05,1e04"
            + ";1e06,1e07;1e07,1e06;1e08,1e09;1e09,1e08;1e0a,1e0b;1e0b,1e0a;1e0c,1e0d;1e0d,1e0c;1e0e,1e0f;1e0f,1e0e"
            + ";1e10,1e11;1e11,1e10;1e12,1e13;1e13,1e12;1e14,1e15;1e15,1e14;1e16,1e17;1e17,1e16;1e18,1e19;1e19,1e18"
            + ";1e1a,1e1b;1e1b,1e1a;1e1c,1e1d;1e1d,1e1c;1e1e,1e1f;1e1f,1e1e;1e20,1e21;1e21,1e20;1e22,1e23;1e23,1e22"
            + ";1e24,1e25;1e25,1e24;1e26,1e27;1e27,1e26;1e28,1e29;1e29,1e28;1e2a,1e2b;1e2b,1e2a;1e2c,1e2d;1e2d,1e2c"
            + ";1e2e,1e2f;1e2f,1e2e;1e30,1e31;1e31,1e30;1e32,1e33;1e33,1e32;1e34,1e35;1e35,1e34;1e36,1e37;1e37,1e36"
            + ";1e38,1e39;1e39,1e38;1e3a,1e3b;1e3b,1e3a;1e3c,1e3d;1e3d,1e3c;1e3e,1e3f;1e3f,1e3e;1e40,1e41;1e41,1e40"
            + ";1e42,1e43;1e43,1e42;1e44,1e45;1e45,1e44;1e46,1e47;1e47,1e46;1e48,1e49;1e49,1e48;1e4a,1e4b;1e4b,1e4a"
            + ";1e4c,1e4d;1e4d,1e4c;1e4e,1e4f;1e4f,1e4e;1e50,1e51;1e51,1e50;1e52,1e53;1e53,1e52;1e54,1e55;1e55,1e54"
            + ";1e56,1e57;1e57,1e56;1e58,1e59;1e59,1e58;1e5a,1e5b;1e5b,1e5a;1e5c,1e5d;1e5d,1e5c;1e5e,1e5f;1e5f,1e5e"
            + ";1e60,1e61,1e9b;1e61,1e60,1e9b;1e62,1e63;1e63,1e62;1e64,1e65;1e65,1e64;1e66,1e67;1e67,1e66;1e68,1e69"
            + ";1e69,1e68;1e6a,1e6b;1e6b,1e6a;1e6c,1e6d;1e6d,1e6c;1e6e,1e6f;1e6f,1e6e;1e70,1e71;1e71,1e70;1e72,1e73"
            + ";1e73,1e72;1e74,1e75;1e75,1e74;1e76,1e77;1e77,1e76;1e78,1e79;1e79,1e78;1e7a,1e7b;1e7b,1e7a;1e7c,1e7d"
            + ";1e7d,1e7c;1e7e,1e7f;1e7f,1e7e;1e80,1e81;1e81,1e80;1e82,1e83;1e83,1e82;1e84,1e85;1e85,1e84;1e86,1e87"
            + ";1e87,1e86;1e88,1e89;1e89,1e88;1e8a,1e8b;1e8b,1e8a;1e8c,1e8d;1e8d,1e8c;1e8e,1e8f;1e8f,1e8e;1e90,1e91"
            + ";1e91,1e90;1e92,1e93;1e93,1e92;1e94,1e95;1e95,1e94;1e9b,1e60,1e61;1e9e,df;1ea0,1ea1;1ea1,1ea0;1ea2,1"
            + "ea3;1ea3,1ea2;1ea4,1ea5;1ea5,1ea4;1ea6,1ea7;1ea7,1ea6;1ea8,1ea9;1ea9,1ea8;1eaa,1eab;1eab,1eaa;1eac,1"
            + "ead;1ead,1eac;1eae,1eaf;1eaf,1eae;1eb0,1eb1;1eb1,1eb0;1eb2,1eb3;1eb3,1eb2;1eb4,1eb5;1eb5,1eb4;1eb6,1"
            + "eb7;1eb7,1eb6;1eb8,1eb9;1eb9,1eb8;1eba,1ebb;1ebb,1eba;1ebc,1ebd;1ebd,1ebc;1ebe,1ebf;1ebf,1ebe;1ec0,1"
            + "ec1;1ec1,1ec0;1ec2,1ec3;1ec3,1ec2;1ec4,1ec5;1ec5,1ec4;1ec6,1ec7;1ec7,1ec6;1ec8,1ec9;1ec9,1ec8;1eca,1"
            + "ecb;1ecb,1eca;1ecc,1ecd;1ecd,1ecc;1ece,1ecf;1ecf,1ece;1ed0,1ed1;1ed1,1ed0;1ed2,1ed3;1ed3,1ed2;1ed4,1"
            + "ed5;1ed5,1ed4;1ed6,1ed7;1ed7,1ed6;1ed8,1ed9;1ed9,1ed8;1eda,1edb;1edb,1eda;1edc,1edd;1edd,1edc;1ede,1"
            + "edf;1edf,1ede;1ee0,1ee1;1ee1,1ee0;1ee2,1ee3;1ee3,1ee2;1ee4,1ee5;1ee5,1ee4;1ee6,1ee7;1ee7,1ee6;1ee8,1"
            + "ee9;1ee9,1ee8;1eea,1eeb;1eeb,1eea;1eec,1eed;1eed,1eec;1eee,1eef;1eef,1eee;1ef0,1ef1;1ef1,1ef0;1ef2,1"
            + "ef3;1ef3,1ef2;1ef4,1ef5;1ef5,1ef4;1ef6,1ef7;1ef7,1ef6;1ef8,1ef9;1ef9,1ef8;1efa,1efb;1efb,1efa;1efc,1"
            + "efd;1efd,1efc;1efe,1eff;1eff,1efe;1f00,1f08;1f01,1f09;1f02,1f0a;1f03,1f0b;1f04,1f0c;1f05,1f0d;1f06,1"
            + "f0e;1f07,1f0f;1f08,1f00;1f09,1f01;1f0a,1f02;1f0b,1f03;1f0c,1f04;1f0d,1f05;1f0e,1f06;1f0f,1f07;1f10,1"
            + "f18;1f11,1f19;1f12,1f1a;1f13,1f1b;1f14,1f1c;1f15,1f1d;1f18,1f10;1f19,1f11;1f1a,1f12;1f1b,1f13;1f1c,1"
            + "f14;1f1d,1f15;1f20,1f28;1f21,1f29;1f22,1f2a;1f23,1f2b;1f24,1f2c;1f25,1f2d;1f26,1f2e;1f27,1f2f;1f28,1"
            + "f20;1f29,1f21;1f2a,1f22;1f2b,1f23;1f2c,1f24;1f2d,1f25;1f2e,1f26;1f2f,1f27;1f30,1f38;1f31,1f39;1f32,1"
            + "f3a;1f33,1f3b;1f34,1f3c;1f35,1f3d;1f36,1f3e;1f37,1f3f;1f38,1f30;1f39,1f31;1f3a,1f32;1f3b,1f33;1f3c,1"
            + "f34;1f3d,1f35;1f3e,1f36;1f3f,1f37;1f40,1f48;1f41,1f49;1f42,1f4a;1f43,1f4b;1f44,1f4c;1f45,1f4d;1f48,1"
            + "f40;1f49,1f41;1f4a,1f42;1f4b,1f43;1f4c,1f44;1f4d,1f45;1f51,1f59;1f53,1f5b;1f55,1f5d;1f57,1f5f;1f59,1"
            + "f51;1f5b,1f53;1f5d,1f55;1f5f,1f57;1f60,1f68;1f61,1f69;1f62,1f6a;1f63,1f6b;1f64,1f6c;1f65,1f6d;1f66,1"
            + "f6e;1f67,1f6f;1f68,1f60;1f69,1f61;1f6a,1f62;1f6b,1f63;1f6c,1f64;1f6d,1f65;1f6e,1f66;1f6f,1f67;1f70,1"
            + "fba;1f71,1fbb;1f72,1fc8;1f73,1fc9;1f74,1fca;1f75,1fcb;1f76,1fda;1f77,1fdb;1f78,1ff8;1f79,1ff9;1f7a,1"
            + "fea;1f7b,1feb;1f7c,1ffa;1f7d,1ffb;1f80,1f88;1f81,1f89;1f82,1f8a;1f83,1f8b;1f84,1f8c;1f85,1f8d;1f86,1"
            + "f8e;1f87,1f8f;1f88,1f80;1f89,1f81;1f8a,1f82;1f8b,1f83;1f8c,1f84;1f8d,1f85;1f8e,1f86;1f8f,1f87;1f90,1"
            + "f98;1f91,1f99;1f92,1f9a;1f93,1f9b;1f94,1f9c;1f95,1f9d;1f96,1f9e;1f97,1f9f;1f98,1f90;1f99,1f91;1f9a,1"
            + "f92;1f9b,1f93;1f9c,1f94;1f9d,1f95;1f9e,1f96;1f9f,1f97;1fa0,1fa8;1fa1,1fa9;1fa2,1faa;1fa3,1fab;1fa4,1"
            + "fac;1fa5,1fad;1fa6,1fae;1fa7,1faf;1fa8,1fa0;1fa9,1fa1;1faa,1fa2;1fab,1fa3;1fac,1fa4;1fad,1fa5;1fae,1"
            + "fa6;1faf,1fa7;1fb0,1fb8;1fb1,1fb9;1fb3,1fbc;1fb8,1fb0;1fb9,1fb1;1fba,1f70;1fbb,1f71;1fbc,1fb3;1fbe,3"
            + "45,399,3b9;1fc3,1fcc;1fc8,1f72;1fc9,1f73;1fca,1f74;1fcb,1f75;1fcc,1fc3;1fd0,1fd8;1fd1,1fd9;1fd3,390;"
            + "1fd8,1fd0;1fd9,1fd1;1fda,1f76;1fdb,1f77;1fe0,1fe8;1fe1,1fe9;1fe3,3b0;1fe5,1fec;1fe8,1fe0;1fe9,1fe1;1"
            + "fea,1f7a;1feb,1f7b;1fec,1fe5;1ff3,1ffc;1ff8,1f78;1ff9,1f79;1ffa,1f7c;1ffb,1f7d;1ffc,1ff3;2126,3a9,3c"
            + "9;212a,4b,6b;212b,c5,e5;2132,214e;214e,2132;2160,2170;2161,2171;2162,2172;2163,2173;2164,2174;2165,2"
            + "175;2166,2176;2167,2177;2168,2178;2169,2179;216a,217a;216b,217b;216c,217c;216d,217d;216e,217e;216f,2"
            + "17f;2170,2160;2171,2161;2172,2162;2173,2163;2174,2164;2175,2165;2176,2166;2177,2167;2178,2168;2179,2"
            + "169;217a,216a;217b,216b;217c,216c;217d,216d;217e,216e;217f,216f;2183,2184;2184,2183;24b6,24d0;24b7,2"
            + "4d1;24b8,24d2;24b9,24d3;24ba,24d4;24bb,24d5;24bc,24d6;24bd,24d7;24be,24d8;24bf,24d9;24c0,24da;24c1,2"
            + "4db;24c2,24dc;24c3,24dd;24c4,24de;24c5,24df;24c6,24e0;24c7,24e1;24c8,24e2;24c9,24e3;24ca,24e4;24cb,2"
            + "4e5;24cc,24e6;24cd,24e7;24ce,24e8;24cf,24e9;24d0,24b6;24d1,24b7;24d2,24b8;24d3,24b9;24d4,24ba;24d5,2"
            + "4bb;24d6,24bc;24d7,24bd;24d8,24be;24d9,24bf;24da,24c0;24db,24c1;24dc,24c2;24dd,24c3;24de,24c4;24df,2"
            + "4c5;24e0,24c6;24e1,24c7;24e2,24c8;24e3,24c9;24e4,24ca;24e5,24cb;24e6,24cc;24e7,24cd;24e8,24ce;24e9,2"
            + "4cf;2c00,2c30;2c01,2c31;2c02,2c32;2c03,2c33;2c04,2c34;2c05,2c35;2c06,2c36;2c07,2c37;2c08,2c38;2c09,2"
            + "c39;2c0a,2c3a;2c0b,2c3b;2c0c,2c3c;2c0d,2c3d;2c0e,2c3e;2c0f,2c3f;2c10,2c40;2c11,2c41;2c12,2c42;2c13,2"
            + "c43;2c14,2c44;2c15,2c45;2c16,2c46;2c17,2c47;2c18,2c48;2c19,2c49;2c1a,2c4a;2c1b,2c4b;2c1c,2c4c;2c1d,2"
            + "c4d;2c1e,2c4e;2c1f,2c4f;2c20,2c50;2c21,2c51;2c22,2c52;2c23,2c53;2c24,2c54;2c25,2c55;2c26,2c56;2c27,2"
            + "c57;2c28,2c58;2c29,2c59;2c2a,2c5a;2c2b,2c5b;2c2c,2c5c;2c2d,2c5d;2c2e,2c5e;2c2f,2c5f;2c30,2c00;2c31,2"
            + "c01;2c32,2c02;2c33,2c03;2c34,2c04;2c35,2c05;2c36,2c06;2c37,2c07;2c38,2c08;2c39,2c09;2c3a,2c0a;2c3b,2"
            + "c0b;2c3c,2c0c;2c3d,2c0d;2c3e,2c0e;2c3f,2c0f;2c40,2c10;2c41,2c11;2c42,2c12;2c43,2c13;2c44,2c14;2c45,2"
            + "c15;2c46,2c16;2c47,2c17;2c48,2c18;2c49,2c19;2c4a,2c1a;2c4b,2c1b;2c4c,2c1c;2c4d,2c1d;2c4e,2c1e;2c4f,2"
            + "c1f;2c50,2c20;2c51,2c21;2c52,2c22;2c53,2c23;2c54,2c24;2c55,2c25;2c56,2c26;2c57,2c27;2c58,2c28;2c59,2"
            + "c29;2c5a,2c2a;2c5b,2c2b;2c5c,2c2c;2c5d,2c2d;2c5e,2c2e;2c5f,2c2f;2c60,2c61;2c61,2c60;2c62,26b;2c63,1d"
            + "7d;2c64,27d;2c65,23a;2c66,23e;2c67,2c68;2c68,2c67;2c69,2c6a;2c6a,2c69;2c6b,2c6c;2c6c,2c6b;2c6d,251;2"
            + "c6e,271;2c6f,250;2c70,252;2c72,2c73;2c73,2c72;2c75,2c76;2c76,2c75;2c7e,23f;2c7f,240;2c80,2c81;2c81,2"
            + "c80;2c82,2c83;2c83,2c82;2c84,2c85;2c85,2c84;2c86,2c87;2c87,2c86;2c88,2c89;2c89,2c88;2c8a,2c8b;2c8b,2"
            + "c8a;2c8c,2c8d;2c8d,2c8c;2c8e,2c8f;2c8f,2c8e;2c90,2c91;2c91,2c90;2c92,2c93;2c93,2c92;2c94,2c95;2c95,2"
            + "c94;2c96,2c97;2c97,2c96;2c98,2c99;2c99,2c98;2c9a,2c9b;2c9b,2c9a;2c9c,2c9d;2c9d,2c9c;2c9e,2c9f;2c9f,2"
            + "c9e;2ca0,2ca1;2ca1,2ca0;2ca2,2ca3;2ca3,2ca2;2ca4,2ca5;2ca5,2ca4;2ca6,2ca7;2ca7,2ca6;2ca8,2ca9;2ca9,2"
            + "ca8;2caa,2cab;2cab,2caa;2cac,2cad;2cad,2cac;2cae,2caf;2caf,2cae;2cb0,2cb1;2cb1,2cb0;2cb2,2cb3;2cb3,2"
            + "cb2;2cb4,2cb5;2cb5,2cb4;2cb6,2cb7;2cb7,2cb6;2cb8,2cb9;2cb9,2cb8;2cba,2cbb;2cbb,2cba;2cbc,2cbd;2cbd,2"
            + "cbc;2cbe,2cbf;2cbf,2cbe;2cc0,2cc1;2cc1,2cc0;2cc2,2cc3;2cc3,2cc2;2cc4,2cc5;2cc5,2cc4;2cc6,2cc7;2cc7,2"
            + "cc6;2cc8,2cc9;2cc9,2cc8;2cca,2ccb;2ccb,2cca;2ccc,2ccd;2ccd,2ccc;2cce,2ccf;2ccf,2cce;2cd0,2cd1;2cd1,2"
            + "cd0;2cd2,2cd3;2cd3,2cd2;2cd4,2cd5;2cd5,2cd4;2cd6,2cd7;2cd7,2cd6;2cd8,2cd9;2cd9,2cd8;2cda,2cdb;2cdb,2"
            + "cda;2cdc,2cdd;2cdd,2cdc;2cde,2cdf;2cdf,2cde;2ce0,2ce1;2ce1,2ce0;2ce2,2ce3;2ce3,2ce2;2ceb,2cec;2cec,2"
            + "ceb;2ced,2cee;2cee,2ced;2cf2,2cf3;2cf3,2cf2;2d00,10a0;2d01,10a1;2d02,10a2;2d03,10a3;2d04,10a4;2d05,1"
            + "0a5;2d06,10a6;2d07,10a7;2d08,10a8;2d09,10a9;2d0a,10aa;2d0b,10ab;2d0c,10ac;2d0d,10ad;2d0e,10ae;2d0f,1"
            + "0af;2d10,10b0;2d11,10b1;2d12,10b2;2d13,10b3;2d14,10b4;2d15,10b5;2d16,10b6;2d17,10b7;2d18,10b8;2d19,1"
            + "0b9;2d1a,10ba;2d1b,10bb;2d1c,10bc;2d1d,10bd;2d1e,10be;2d1f,10bf;2d20,10c0;2d21,10c1;2d22,10c2;2d23,1"
            + "0c3;2d24,10c4;2d25,10c5;2d27,10c7;2d2d,10cd;a640,a641;a641,a640;a642,a643;a643,a642;a644,a645;a645,a"
            + "644;a646,a647;a647,a646;a648,a649;a649,a648;a64a,1c88,a64b;a64b,1c88,a64a;a64c,a64d;a64d,a64c;a64e,a"
            + "64f;a64f,a64e;a650,a651;a651,a650;a652,a653;a653,a652;a654,a655;a655,a654;a656,a657;a657,a656;a658,a"
            + "659;a659,a658;a65a,a65b;a65b,a65a;a65c,a65d;a65d,a65c;a65e,a65f;a65f,a65e;a660,a661;a661,a660;a662,a"
            + "663;a663,a662;a664,a665;a665,a664;a666,a667;a667,a666;a668,a669;a669,a668;a66a,a66b;a66b,a66a;a66c,a"
            + "66d;a66d,a66c;a680,a681;a681,a680;a682,a683;a683,a682;a684,a685;a685,a684;a686,a687;a687,a686;a688,a"
            + "689;a689,a688;a68a,a68b;a68b,a68a;a68c,a68d;a68d,a68c;a68e,a68f;a68f,a68e;a690,a691;a691,a690;a692,a"
            + "693;a693,a692;a694,a695;a695,a694;a696,a697;a697,a696;a698,a699;a699,a698;a69a,a69b;a69b,a69a;a722,a"
            + "723;a723,a722;a724,a725;a725,a724;a726,a727;a727,a726;a728,a729;a729,a728;a72a,a72b;a72b,a72a;a72c,a"
            + "72d;a72d,a72c;a72e,a72f;a72f,a72e;a732,a733;a733,a732;a734,a735;a735,a734;a736,a737;a737,a736;a738,a"
            + "739;a739,a738;a73a,a73b;a73b,a73a;a73c,a73d;a73d,a73c;a73e,a73f;a73f,a73e;a740,a741;a741,a740;a742,a"
            + "743;a743,a742;a744,a745;a745,a744;a746,a747;a747,a746;a748,a749;a749,a748;a74a,a74b;a74b,a74a;a74c,a"
            + "74d;a74d,a74c;a74e,a74f;a74f,a74e;a750,a751;a751,a750;a752,a753;a753,a752;a754,a755;a755,a754;a756,a"
            + "757;a757,a756;a758,a759;a759,a758;a75a,a75b;a75b,a75a;a75c,a75d;a75d,a75c;a75e,a75f;a75f,a75e;a760,a"
            + "761;a761,a760;a762,a763;a763,a762;a764,a765;a765,a764;a766,a767;a767,a766;a768,a769;a769,a768;a76a,a"
            + "76b;a76b,a76a;a76c,a76d;a76d,a76c;a76e,a76f;a76f,a76e;a779,a77a;a77a,a779;a77b,a77c;a77c,a77b;a77d,1"
            + "d79;a77e,a77f;a77f,a77e;a780,a781;a781,a780;a782,a783;a783,a782;a784,a785;a785,a784;a786,a787;a787,a"
            + "786;a78b,a78c;a78c,a78b;a78d,265;a790,a791;a791,a790;a792,a793;a793,a792;a794,a7c4;a796,a797;a797,a7"
            + "96;a798,a799;a799,a798;a79a,a79b;a79b,a79a;a79c,a79d;a79d,a79c;a79e,a79f;a79f,a79e;a7a0,a7a1;a7a1,a7"
            + "a0;a7a2,a7a3;a7a3,a7a2;a7a4,a7a5;a7a5,a7a4;a7a6,a7a7;a7a7,a7a6;a7a8,a7a9;a7a9,a7a8;a7aa,266;a7ab,25c"
            + ";a7ac,261;a7ad,26c;a7ae,26a;a7b0,29e;a7b1,287;a7b2,29d;a7b3,ab53;a7b4,a7b5;a7b5,a7b4;a7b6,a7b7;a7b7,"
            + "a7b6;a7b8,a7b9;a7b9,a7b8;a7ba,a7bb;a7bb,a7ba;a7bc,a7bd;a7bd,a7bc;a7be,a7bf;a7bf,a7be;a7c0,a7c1;a7c1,"
            + "a7c0;a7c2,a7c3;a7c3,a7c2;a7c4,a794;a7c5,282;a7c6,1d8e;a7c7,a7c8;a7c8,a7c7;a7c9,a7ca;a7ca,a7c9;a7cb,2"
            + "64;a7cc,a7cd;a7cd,a7cc;a7d0,a7d1;a7d1,a7d0;a7d6,a7d7;a7d7,a7d6;a7d8,a7d9;a7d9,a7d8;a7da,a7db;a7db,a7"
            + "da;a7dc,19b;a7f5,a7f6;a7f6,a7f5;ab53,a7b3;ab70,13a0;ab71,13a1;ab72,13a2;ab73,13a3;ab74,13a4;ab75,13a"
            + "5;ab76,13a6;ab77,13a7;ab78,13a8;ab79,13a9;ab7a,13aa;ab7b,13ab;ab7c,13ac;ab7d,13ad;ab7e,13ae;ab7f,13a"
            + "f;ab80,13b0;ab81,13b1;ab82,13b2;ab83,13b3;ab84,13b4;ab85,13b5;ab86,13b6;ab87,13b7;ab88,13b8;ab89,13b"
            + "9;ab8a,13ba;ab8b,13bb;ab8c,13bc;ab8d,13bd;ab8e,13be;ab8f,13bf;ab90,13c0;ab91,13c1;ab92,13c2;ab93,13c"
            + "3;ab94,13c4;ab95,13c5;ab96,13c6;ab97,13c7;ab98,13c8;ab99,13c9;ab9a,13ca;ab9b,13cb;ab9c,13cc;ab9d,13c"
            + "d;ab9e,13ce;ab9f,13cf;aba0,13d0;aba1,13d1;aba2,13d2;aba3,13d3;aba4,13d4;aba5,13d5;aba6,13d6;aba7,13d"
            + "7;aba8,13d8;aba9,13d9;abaa,13da;abab,13db;abac,13dc;abad,13dd;abae,13de;abaf,13df;abb0,13e0;abb1,13e"
            + "1;abb2,13e2;abb3,13e3;abb4,13e4;abb5,13e5;abb6,13e6;abb7,13e7;abb8,13e8;abb9,13e9;abba,13ea;abbb,13e"
            + "b;abbc,13ec;abbd,13ed;abbe,13ee;abbf,13ef;fb05,fb06;fb06,fb05;ff21,ff41;ff22,ff42;ff23,ff43;ff24,ff4"
            + "4;ff25,ff45;ff26,ff46;ff27,ff47;ff28,ff48;ff29,ff49;ff2a,ff4a;ff2b,ff4b;ff2c,ff4c;ff2d,ff4d;ff2e,ff4"
            + "e;ff2f,ff4f;ff30,ff50;ff31,ff51;ff32,ff52;ff33,ff53;ff34,ff54;ff35,ff55;ff36,ff56;ff37,ff57;ff38,ff5"
            + "8;ff39,ff59;ff3a,ff5a;ff41,ff21;ff42,ff22;ff43,ff23;ff44,ff24;ff45,ff25;ff46,ff26;ff47,ff27;ff48,ff2"
            + "8;ff49,ff29;ff4a,ff2a;ff4b,ff2b;ff4c,ff2c;ff4d,ff2d;ff4e,ff2e;ff4f,ff2f;ff50,ff30;ff51,ff31;ff52,ff3"
            + "2;ff53,ff33;ff54,ff34;ff55,ff35;ff56,ff36;ff57,ff37;ff58,ff38;ff59,ff39;ff5a,ff3a;10400,10428;10401,"
            + "10429;10402,1042a;10403,1042b;10404,1042c;10405,1042d;10406,1042e;10407,1042f;10408,10430;10409,1043"
            + "1;1040a,10432;1040b,10433;1040c,10434;1040d,10435;1040e,10436;1040f,10437;10410,10438;10411,10439;10"
            + "412,1043a;10413,1043b;10414,1043c;10415,1043d;10416,1043e;10417,1043f;10418,10440;10419,10441;1041a,"
            + "10442;1041b,10443;1041c,10444;1041d,10445;1041e,10446;1041f,10447;10420,10448;10421,10449;10422,1044"
            + "a;10423,1044b;10424,1044c;10425,1044d;10426,1044e;10427,1044f;10428,10400;10429,10401;1042a,10402;10"
            + "42b,10403;1042c,10404;1042d,10405;1042e,10406;1042f,10407;10430,10408;10431,10409;10432,1040a;10433,"
            + "1040b;10434,1040c;10435,1040d;10436,1040e;10437,1040f;10438,10410;10439,10411;1043a,10412;1043b,1041"
            + "3;1043c,10414;1043d,10415;1043e,10416;1043f,10417;10440,10418;10441,10419;10442,1041a;10443,1041b;10"
            + "444,1041c;10445,1041d;10446,1041e;10447,1041f;10448,10420;10449,10421;1044a,10422;1044b,10423;1044c,"
            + "10424;1044d,10425;1044e,10426;1044f,10427;104b0,104d8;104b1,104d9;104b2,104da;104b3,104db;104b4,104d"
            + "c;104b5,104dd;104b6,104de;104b7,104df;104b8,104e0;104b9,104e1;104ba,104e2;104bb,104e3;104bc,104e4;10"
            + "4bd,104e5;104be,104e6;104bf,104e7;104c0,104e8;104c1,104e9;104c2,104ea;104c3,104eb;104c4,104ec;104c5,"
            + "104ed;104c6,104ee;104c7,104ef;104c8,104f0;104c9,104f1;104ca,104f2;104cb,104f3;104cc,104f4;104cd,104f"
            + "5;104ce,104f6;104cf,104f7;104d0,104f8;104d1,104f9;104d2,104fa;104d3,104fb;104d8,104b0;104d9,104b1;10"
            + "4da,104b2;104db,104b3;104dc,104b4;104dd,104b5;104de,104b6;104df,104b7;104e0,104b8;104e1,104b9;104e2,"
            + "104ba;104e3,104bb;104e4,104bc;104e5,104bd;104e6,104be;104e7,104bf;104e8,104c0;104e9,104c1;104ea,104c"
            + "2;104eb,104c3;104ec,104c4;104ed,104c5;104ee,104c6;104ef,104c7;104f0,104c8;104f1,104c9;104f2,104ca;10"
            + "4f3,104cb;104f4,104cc;104f5,104cd;104f6,104ce;104f7,104cf;104f8,104d0;104f9,104d1;104fa,104d2;104fb,"
            + "104d3;10570,10597;10571,10598;10572,10599;10573,1059a;10574,1059b;10575,1059c;10576,1059d;10577,1059"
            + "e;10578,1059f;10579,105a0;1057a,105a1;1057c,105a3;1057d,105a4;1057e,105a5;1057f,105a6;10580,105a7;10"
            + "581,105a8;10582,105a9;10583,105aa;10584,105ab;10585,105ac;10586,105ad;10587,105ae;10588,105af;10589,"
            + "105b0;1058a,105b1;1058c,105b3;1058d,105b4;1058e,105b5;1058f,105b6;10590,105b7;10591,105b8;10592,105b"
            + "9;10594,105bb;10595,105bc;10597,10570;10598,10571;10599,10572;1059a,10573;1059b,10574;1059c,10575;10"
            + "59d,10576;1059e,10577;1059f,10578;105a0,10579;105a1,1057a;105a3,1057c;105a4,1057d;105a5,1057e;105a6,"
            + "1057f;105a7,10580;105a8,10581;105a9,10582;105aa,10583;105ab,10584;105ac,10585;105ad,10586;105ae,1058"
            + "7;105af,10588;105b0,10589;105b1,1058a;105b3,1058c;105b4,1058d;105b5,1058e;105b6,1058f;105b7,10590;10"
            + "5b8,10591;105b9,10592;105bb,10594;105bc,10595;10c80,10cc0;10c81,10cc1;10c82,10cc2;10c83,10cc3;10c84,"
            + "10cc4;10c85,10cc5;10c86,10cc6;10c87,10cc7;10c88,10cc8;10c89,10cc9;10c8a,10cca;10c8b,10ccb;10c8c,10cc"
            + "c;10c8d,10ccd;10c8e,10cce;10c8f,10ccf;10c90,10cd0;10c91,10cd1;10c92,10cd2;10c93,10cd3;10c94,10cd4;10"
            + "c95,10cd5;10c96,10cd6;10c97,10cd7;10c98,10cd8;10c99,10cd9;10c9a,10cda;10c9b,10cdb;10c9c,10cdc;10c9d,"
            + "10cdd;10c9e,10cde;10c9f,10cdf;10ca0,10ce0;10ca1,10ce1;10ca2,10ce2;10ca3,10ce3;10ca4,10ce4;10ca5,10ce"
            + "5;10ca6,10ce6;10ca7,10ce7;10ca8,10ce8;10ca9,10ce9;10caa,10cea;10cab,10ceb;10cac,10cec;10cad,10ced;10"
            + "cae,10cee;10caf,10cef;10cb0,10cf0;10cb1,10cf1;10cb2,10cf2;10cc0,10c80;10cc1,10c81;10cc2,10c82;10cc3,"
            + "10c83;10cc4,10c84;10cc5,10c85;10cc6,10c86;10cc7,10c87;10cc8,10c88;10cc9,10c89;10cca,10c8a;10ccb,10c8"
            + "b;10ccc,10c8c;10ccd,10c8d;10cce,10c8e;10ccf,10c8f;10cd0,10c90;10cd1,10c91;10cd2,10c92;10cd3,10c93;10"
            + "cd4,10c94;10cd5,10c95;10cd6,10c96;10cd7,10c97;10cd8,10c98;10cd9,10c99;10cda,10c9a;10cdb,10c9b;10cdc,"
            + "10c9c;10cdd,10c9d;10cde,10c9e;10cdf,10c9f;10ce0,10ca0;10ce1,10ca1;10ce2,10ca2;10ce3,10ca3;10ce4,10ca"
            + "4;10ce5,10ca5;10ce6,10ca6;10ce7,10ca7;10ce8,10ca8;10ce9,10ca9;10cea,10caa;10ceb,10cab;10cec,10cac;10"
            + "ced,10cad;10cee,10cae;10cef,10caf;10cf0,10cb0;10cf1,10cb1;10cf2,10cb2;10d50,10d70;10d51,10d71;10d52,"
            + "10d72;10d53,10d73;10d54,10d74;10d55,10d75;10d56,10d76;10d57,10d77;10d58,10d78;10d59,10d79;10d5a,10d7"
            + "a;10d5b,10d7b;10d5c,10d7c;10d5d,10d7d;10d5e,10d7e;10d5f,10d7f;10d60,10d80;10d61,10d81;10d62,10d82;10"
            + "d63,10d83;10d64,10d84;10d65,10d85;10d70,10d50;10d71,10d51;10d72,10d52;10d73,10d53;10d74,10d54;10d75,"
            + "10d55;10d76,10d56;10d77,10d57;10d78,10d58;10d79,10d59;10d7a,10d5a;10d7b,10d5b;10d7c,10d5c;10d7d,10d5"
            + "d;10d7e,10d5e;10d7f,10d5f;10d80,10d60;10d81,10d61;10d82,10d62;10d83,10d63;10d84,10d64;10d85,10d65;11"
            + "8a0,118c0;118a1,118c1;118a2,118c2;118a3,118c3;118a4,118c4;118a5,118c5;118a6,118c6;118a7,118c7;118a8,"
            + "118c8;118a9,118c9;118aa,118ca;118ab,118cb;118ac,118cc;118ad,118cd;118ae,118ce;118af,118cf;118b0,118d"
            + "0;118b1,118d1;118b2,118d2;118b3,118d3;118b4,118d4;118b5,118d5;118b6,118d6;118b7,118d7;118b8,118d8;11"
            + "8b9,118d9;118ba,118da;118bb,118db;118bc,118dc;118bd,118dd;118be,118de;118bf,118df;118c0,118a0;118c1,"
            + "118a1;118c2,118a2;118c3,118a3;118c4,118a4;118c5,118a5;118c6,118a6;118c7,118a7;118c8,118a8;118c9,118a"
            + "9;118ca,118aa;118cb,118ab;118cc,118ac;118cd,118ad;118ce,118ae;118cf,118af;118d0,118b0;118d1,118b1;11"
            + "8d2,118b2;118d3,118b3;118d4,118b4;118d5,118b5;118d6,118b6;118d7,118b7;118d8,118b8;118d9,118b9;118da,"
            + "118ba;118db,118bb;118dc,118bc;118dd,118bd;118de,118be;118df,118bf;16e40,16e60;16e41,16e61;16e42,16e6"
            + "2;16e43,16e63;16e44,16e64;16e45,16e65;16e46,16e66;16e47,16e67;16e48,16e68;16e49,16e69;16e4a,16e6a;16"
            + "e4b,16e6b;16e4c,16e6c;16e4d,16e6d;16e4e,16e6e;16e4f,16e6f;16e50,16e70;16e51,16e71;16e52,16e72;16e53,"
            + "16e73;16e54,16e74;16e55,16e75;16e56,16e76;16e57,16e77;16e58,16e78;16e59,16e79;16e5a,16e7a;16e5b,16e7"
            + "b;16e5c,16e7c;16e5d,16e7d;16e5e,16e7e;16e5f,16e7f;16e60,16e40;16e61,16e41;16e62,16e42;16e63,16e43;16"
            + "e64,16e44;16e65,16e45;16e66,16e46;16e67,16e47;16e68,16e48;16e69,16e49;16e6a,16e4a;16e6b,16e4b;16e6c,"
            + "16e4c;16e6d,16e4d;16e6e,16e4e;16e6f,16e4f;16e70,16e50;16e71,16e51;16e72,16e52;16e73,16e53;16e74,16e5"
            + "4;16e75,16e55;16e76,16e56;16e77,16e57;16e78,16e58;16e79,16e59;16e7a,16e5a;16e7b,16e5b;16e7c,16e5c;16"
            + "e7d,16e5d;16e7e,16e5e;16e7f,16e5f;1e900,1e922;1e901,1e923;1e902,1e924;1e903,1e925;1e904,1e926;1e905,"
            + "1e927;1e906,1e928;1e907,1e929;1e908,1e92a;1e909,1e92b;1e90a,1e92c;1e90b,1e92d;1e90c,1e92e;1e90d,1e92"
            + "f;1e90e,1e930;1e90f,1e931;1e910,1e932;1e911,1e933;1e912,1e934;1e913,1e935;1e914,1e936;1e915,1e937;1e"
            + "916,1e938;1e917,1e939;1e918,1e93a;1e919,1e93b;1e91a,1e93c;1e91b,1e93d;1e91c,1e93e;1e91d,1e93f;1e91e,"
            + "1e940;1e91f,1e941;1e920,1e942;1e921,1e943;1e922,1e900;1e923,1e901;1e924,1e902;1e925,1e903;1e926,1e90"
            + "4;1e927,1e905;1e928,1e906;1e929,1e907;1e92a,1e908;1e92b,1e909;1e92c,1e90a;1e92d,1e90b;1e92e,1e90c;1e"
            + "92f,1e90d;1e930,1e90e;1e931,1e90f;1e932,1e910;1e933,1e911;1e934,1e912;1e935,1e913;1e936,1e914;1e937,"
            + "1e915;1e938,1e916;1e939,1e917;1e93a,1e918;1e93b,1e919;1e93c,1e91a;1e93d,1e91b;1e93e,1e91c;1e93f,1e91"
            + "d;1e940,1e91e;1e941,1e91f;1e942,1e920;1e943,1e921";

    /** Ranges as base-36 `gap[.length-1]` after the previous one, or null for no such set. */
    static String set(String name) {
        int colon = name.indexOf(':');
        switch (colon < 0 ? name : name.substring(0, colon)) {
        case "gc": return gcSet(name);
        case "sc": return scSet(name);
        case "scx": return scxSet(name);
        case "bool": return boolSet(name);
        case "gcb": return gcbSet(name);
        case "wb": return wbSet(name);
        case "sb": return sbSet(name);
        case "age": return ageSet(name);
        case "word": return
            "1c.9 7.p 4 1.p 1b a 4 5.m 1.u 1.cp 4.b e.4 7 1 h.38 1.1 2.3 1 6 1.2 1 1.j 1.2a 1.3u 1.4s 1.11 2 6.14"
            + " 8.18 1 1.1 1.1 1 8.q 4.3 t.a 5.21 4.2t 1.7 2.9 1.i 2 g.1m 2.2s e.1h 4 2 2.19 i.r 4.a 5.n 1.5 8.22 1"
            + ".3k 2.9 1.i 1.7 2.1 2.l 1.6 1 3.3 2.8 2.1 2.3 8 4.1 1.4 2.b a 1 2.2 1.5 4.1 2.l 1.6 1.1 1.1 1.1 2 1."
            + "4 4.1 2.2 3 7.3 1 7.f b.2 1.8 1.2 1.l 1.6 1.1 1.4 2.9 1.2 1.2 2 f.3 2.9 9.6 1.2 1.7 2.1 2.l 1.6 1.1 "
            + "1.4 2.8 2.1 2.2 7.2 4.1 1.4 2.9 1 g.1 1.5 3.2 1.3 3.1 1 1.1 3.1 3.2 3.b 4.4 3.2 1.3 2 6 e.9 g.c 1.2 "
            + "1.m 1.f 2.8 1.2 1.3 7.1 1.2 2 2.3 2.9 g.3 1.7 1.2 1.m 1.9 1.4 2.8 1.2 1.3 7.1 6.1 1.3 2.9 1.2 c.c 1."
            + "2 1.1e 1.2 1.4 5.3 7.4 2.9 a.5 1.2 1.h 3.n 1.8 1 2.6 3 4.5 1 1.7 6.9 2.1 d.1l 5.e 1.9 13.1 1 1.4 1.n"
            + " 1 1.m 2.4 1 1.6 1.9 2.3 w n.1 6.9 b 1 1 4.9 1.z 4.j 1.h 1.z 9 1l.21 6.25 2.11 1 5 2.16 1.98 1.3 2.6"
            + " 1 1.3 2.14 1.3 2.w 1.3 2.6 1 1.3 2.e 1.1k 1.3 2.1u 2.2 w.f g.2d 2.5 3.h7 2.g 1.p 5.22 3.a 7.l 9.l b"
            + ".j c.c 1.2 1.1 c.2b 3 4.1 2.9 x.2 1.a 6.2g 7.16 5.1x a.u 1.b 4.b a.13 2.4 b.17 4.p 6.9 12.r 4.1q 1.s"
            + " 2.a 6.9 d 8.u 1d.24 3.9 h.8 c.37 c.1j 8.9 3.1c 2.a 5.16 2.2 g.2 1.12 5.et 2.5 2.11 2.5 2.7 1 1 1 1."
            + "u 2.1g 1.6 1 3.2 1.6 3.3 2.5 4.c 5.2 1.6 f.1 1d.1 j s d g.c 1f.w h 4 2.9 1 3.4 6 1 1 1.3 1.a 2.3 5.4"
            + " 4 h.14 ml.1f 1ee.6c 6.8 c.11 1 5 2.1j 7 f.n 9.6 1.6 1.6 1.6 1.6 1.6 1.6 1.6 1.v 1b d1.2 p.e 1.4 2.4"
            + " 4.2d 2.1 2.2 1.2h 1.3 5.16 1.2l h.v 1c.f e8.533 1s.h3g 1v.19 2.7g 3.r k.1e 1.9 1.36 11.8 2.2u 2.1u "
            + "2.1 1 1.7 l.1h 4 j.1f c.1x a.9 6.n 3 1.1c 2.z c.s 3.1s e.a 6.u 1.1i 9.d 2.9 6.m 3.20 o.2 2.f 2.4 a.5"
            + " 2.5 2.5 9.6 1.6 1.16 1.d 6.3e 1.1 2.9 6.8mb c.m 4.1c 6is.a5 2.2x 12.6 c.4 5.b 1.c 1.4 1 1.1 1.1 1.2"
            + "z x.a2 i.1r 2.1h 14.b 4.f g.f 3.1 o.2 w.4 1.3q j.9 7.p 4 1.p b.2g 3.5 2.5 2.5 2.2 z.b 1.p 1.i 1.1 1."
            + "e 2.d y.3e 1x.1g 3s 3m.s 3.1c f v.v d.t 5.16 5.t 2.z 4.7 1.4 16.4d 2.9 6.z 4.z 4.13 8.1f c.a 1.e 1.6"
            + " 1.1 1.a 1.e 1.6 1.1 3.1f c.8m 9.l a.7 o.5 1.15 1.8 1x.5 2 1.17 1.1 3 2.m a.m 9.u 1t.i 1.1 a.l a.p 1"
            + "y.1j 6.1 1s.3 1.1 5.7 1.2 1.s 2.2 4 w.s 3.s z.7 1.t p.1h a.l a.i d.h 32.20 1j.1e d.1e d.13 8.9 6.11 "
            + "3.4 1.m 6y.15 1.1 3.1 g.2 1j.w a 8.w v.l 16.k r.m 9.1y v.f 9.1n 7 d.o 7.9 6.1g 1.9 4.3 8.z 2 9.1w 4."
            + "3 1.c 1 z.h 1.10 6.3 1q.6 1 1.3 1.e 1.9 7.1m 5.9 6.3 1.7 2.1 2.l 1.6 1.1 1.4 1.9 2.1 2.2 2 6 5.6 2.6"
            + " 3.4 b.9 1 2 1.11 1.9 1 2 1.3 1.7 d.1 t.22 5.9 4.3 u.1x 1 8.9 4m.1h 2.8 n.5 y.1s 3 b.9 12.1k 7.9 6.j"
            + " s.q 2.e 4.9 6.6 55.1m 2t.21 l.7 2 2.7 1.1 1.t 1.1 2.8 c.9 1y.7 2.19 2.7 1.1 r.1q 8 8.21 3 i.20 5j.w"
            + " f.9 6.8 1.18 1.8 f.9 o.t 2.l 1.d 21.6 1.1 1.17 3 1.1 1.8 8.9 6.5 1.1 1.10 1.1 1.5 7.9 8m.m 9.g 1.14"
            + " 3.4 d.a 2d 27.pl 2u.32 h.5f 218.2o f.tr g.l a.32y 5.g6 5a1.1l 1c6.fs 7.u 1.9 6.26 1.9 6.t 2.4 b.1i "
            + "9.3 c.9 9.k 5.i c0.18 3.9 5i.1r 3k.22 4.1k 7.g 1s.1 1.1 b.1 e.4qf 8.yd 15.9 6w7.3 1.6 1.1 1.82 f t.2"
            + " 2 e.3 8.az 1s4.2y 5.c 3.8 7.9 3.1 381.9 ee.19 2.m f2.4 3.5 8.7 2.6 u.3 44.2 cb.2c 1.1y 1.1 2 2.1 2."
            + "3 1.b 1 1.6 1.1s 1.3 2.7 1.6 1.r 1.3 1.4 1 3.6 1.9f 2.o 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.7 2.1d"
            + " e8.1i 4.1d 8 e m.4 1.e uo.u 6.5 5x.6 1.g 2.6 1.1 1.4 5.1p x 34.18 3.d 2.9 4 8x.u h.1l d2.15 5y.16 d"
            + "h.6 1.3 1.1 1.e 1.5g b.6 15.23 4.9 x2.3 1.q 1.1 1 2 1.9 1.3 1 1 6 4 1 1 1.2 1.1 1 2 1 1 1 1 1.1 1 2."
            + "3 1.6 1.3 1.3 1 1.9 1.g 5.2 1.4 1.g hg.p 6.p 6.p 21y.9 sm.wyn w.37d 6.65 2.4g1 e.5rk f.h9 1wi.f1 15u"
            + ".3t6 5.38f f9e8.6n";
        default: return null;
        }
    }

    private static String gcSet(String name) {
        switch (name) {
        case "gc:Cased_Letter": return
            "1t.p 6.p 1m a.m 1.u 1.5e 1.3 4.5r 1.q 5c.3 2.1 3.2 1 6 1.2 1 1.j 1.2a 1.3u 8.4l 1.11 9.14 26v.11 1 5"
            + " 2.16 2.2 io.2d 2.5 1oi.a 5.16 2.2 1s.17 1r.c 1.x 2t.7p 2.5 2.11 2.5 2.7 1 1 1 1.u 2.1g 1.6 1 3.2 1."
            + "6 3.3 2.5 4.c 5.2 1.6 79 4 2.9 1 3.4 6 1 1 1.3 1.5 4 2.3 5.4 4 1g.1 22j.3f 2.2u 6.3 3.1 c.11 1 5 nwy"
            + ".19 i.r 3q.25 1.m 3.3 1.1p 2.1 1 1.7 o.1 3 mt.16 5.8 7.27 fnk.6 c.4 sp.p 6.p x1.27 2o.z 4.z 38.a 1.e"
            + " 1.6 1.1 1.a 1.e 1.6 1.1 1c3.1e d.1e 2l.l a.l 26y.1r gv4.1r k1s.2c 1.1y 1.1 2 2.1 2.3 1.b 1 1.6 1.1s"
            + " 1.3 2.7 1.6 1.r 1.3 1.4 1 3.6 1.9f 2.o 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.7 1f8.9 1.j 6.5 1xx.1v";
        case "gc:Close_Punctuation": return
            "15 1f v 2wt 1 1ge 1wp 1j f hm 1 u u6 1 1 1 1 1 1 28 w 1 1 1 1 b8 1 1 1 1 1 1 1 1 1 1 1s 1 x th 1 1 1"
            + " 18 1 1 1 bw 1 1 1 1 3 1 1 1 2.1 14im 61 t 1 1 1 1 1 1 1 3 h 1 1 4q 1f v 2 2";
        case "gc:Connector_Punctuation": return
            "2n 6an.1 j 17tq.1 o.2 6n";
        case "gc:Control": return
            "0.v 2n.w";
        case "gc:Currency_Symbol": return
            "10 3h.3 yx 3f du.1 du.1 7 6t 7b g5 1wb 1qc.w qrb gxv 30 4a 63.1 3.1 6ba.3 12ji 1ww";
        case "gc:Dash_Punctuation": return
            "19 124 1f 2td sl 1l5.5 2rl 2 v.1 4 s ce j 33 14ls.1 11 a 4p 2u8 8u";
        case "gc:Decimal_Number": return
            "1c.9 17q.9 3q.9 5i.9 bg.9 3a.9 3a.9 3a.9 3a.9 3a.9 3a.9 3a.9 3a.9 3a.9 2o.9 3a.9 1y.9 7q.9 1y.9 1fq."
            + "9 12.9 8c.9 3k.9 4m.9 6.9 52.9 2e.9 3q.9 6.9 r7q.9 iu.9 12.9 5i.9 m.9 2e.9 ba.9 geu.9 13a.9 1om.9 6."
            + "9 m4.9 3k.9 1o.9 40.9 7q.9 9i.9 3a.9 ae.9 2u.9 6.j 24.9 bq.9 2u.9 ie.9 2e.9 6u.9 1y.9 bq.9 d06.9 1t2"
            + ".9 2e.9 3q.9 eu.9 iuu.9 250.1d 1ts.9 bq.9 dy.9 6v.9 np.9 3o6.9";
        case "gc:Enclosing_Mark": return
            "w8.1 4dw 17i.3 1.2 qdn.2";
        case "gc:Final_Punctuation": return
            "57 671 3 s 2q0 1 4 2 f 3";
        case "gc:Format": return
            "4t 11u.5 m 5c 1d ao.1 28 2zv 1ks.4 q.4 1d.4 1.9 17yn 6x.2 3b5 f 6zm.f qxs.3 43z.7 h406 u.2n";
        case "gc:Initial_Punctuation": return
            "4r 67g 2.1 2 p 2q0 1 4 2 f 3";
        case "gc:Letter": return
            "1t.p 6.p 1b a 4 5.m 1.u 1.cp 4.b e.4 7 1 3l.4 1.1 2.3 1 6 1.2 1 1.j 1.2a 1.3u 8.4l 1.11 2 6.14 1z.q "
            + "4.3 19.16 z.1 1.2q 1 f.1 7.1 a.2 2 g 1.t t.2g b o.w 9.1 4 5.l 4 9 3 n.o 7.a 5.n 1.5 h.15 1m.1h 3 i 7"
            + ".9 f.f 4.7 2.1 2.l 1.6 1 3.3 3 g d.1 1.2 e.1 a 8.5 4.1 2.l 1.6 1.1 1.1 1.1 v.3 1 j.2 g.8 1.2 1.l 1.6"
            + " 1.1 1.4 3 i f.1 n b.7 2.1 2.l 1.6 1.1 1.4 3 u.1 1.2 f h 1.5 3.2 1.3 3.1 1 1.1 3.1 3.2 3.b m 1g.7 1."
            + "2 1.m 1.f 3 q.2 2 2.1 u 4.7 1.2 1.m 1.9 1.4 3 v.1 1.1 f.1 h.8 1.2 1.14 2 g 5.2 8.2 o.5 5.h 3.n 1.8 1"
            + " 2.6 1m.1b 1.1 c.6 1m.1 1 1.4 1.n 1 1.9 1.1 9 2.4 1 l.3 w 1r.7 1.z r.4 37.16 k g.5 4.3 3 3.1 7.2 4.c"
            + " c h.11 1 5 2.16 1.98 1.3 2.6 1 1.3 2.14 1.3 2.w 1.3 2.6 1 1.3 2.e 1.1k 1.3 2.1u 11.f g.2d 2.5 3.h7 "
            + "2.g 1.p 5.22 6.7 7.h d.i e.h e.c 1.2 f.1f z 4 1v.2g 7.4 2.x 1 5.1x a.u 1d.t 2.4 b.17 4.p 1i.m 9.1g 2"
            + "a 2l.1a h.7 1i.t d.1 a.17 q.z 15.2 a.z 2.a 5.16 2.2 15.3 1.5 1.1 3 5.5b 1s.7p 2.5 2.11 2.5 2.7 1 1 1"
            + " 1.u 2.1g 1.6 1 3.2 1.6 3.3 2.5 4.c 5.2 1.6 38 d g.c 2t 4 2.9 1 3.4 6 1 1 1.3 1.a 2.3 5.4 4 1g.1 22j"
            + ".6c 6.3 3.1 c.11 1 5 2.1j 7 g.m 9.6 1.6 1.6 1.6 1.6 1.6 1.6 1.6 28 d1.1 16.4 5.1 4.2d 6.2 1.2h 1.3 5"
            + ".16 1.2l h.v 1c.f e8.533 1s.h3g 1v.19 2.7g 3.f a.1 k.1a g.u 2.1x 1d.8 2.2u 2.1u 2.1 1 1.7 l.f 1.2 1."
            + "3 1.m t.1f e.1d 1q.5 3 1.1 b.r a.m p.s 7.1a s g.4 1.9 a.4 1.14 n.2 1.7 k.m 3 3.1d 1 3.1 2.4 2 1 o.2 "
            + "2.a 7.2 c.5 2.5 2.5 9.6 1.6 1.16 1.d 6.36 t.8mb c.m 4.1c 6is.a5 2.2x 12.6 c.4 5 1.9 1.c 1.4 1 1.1 1."
            + "1 1.2z x.a2 i.1r 2.1h 14.b 38.4 1.3q 10.p 6.p b.2g 3.5 2.5 2.5 2.2 z.b 1.p 1.i 1.1 1.e 2.d y.3e at.s"
            + " 3.1c 1b.v d.j 1.7 6.11 a.t 2.z 4.7 1c.4d i.z 4.z 4.13 8.1f c.a 1.e 1.6 1.1 1.a 1.e 1.6 1.1 3.1f c.8"
            + "m 9.l a.7 o.5 1.15 1.8 1x.5 2 1.17 1.1 3 2.m a.m 9.u 1t.i 1.1 a.l a.p 1y.1j 6.1 1s f.3 1.2 1.s 16.s "
            + "3.s z.7 1.r r.1h a.l a.i d.h 32.20 1j.1e d.1e d.z 12.r 9.m 6y.15 6.1 g.2 1n.s a 8.l 16.h 1a.k r.m c."
            + "1g 1l.1 2 d.18 w.o q.z t 2 8.y 3 c.1b e.3 l 1 z.h 1.o j.1 1r.6 1 1.3 1.e 1.9 7.1a 12.7 2.1 2.l 1.6 1"
            + ".1 1.4 3 i c.4 u.9 1 2 1.11 1 p 1 18.1g i.3 k.2 u.1b k.1 1 54.1a 15.3 10.1b k 1n.16 d 1z.q 11.6 55.1"
            + "7 38.1r v.7 2 2.7 1.1 1.n f 1 2m.7 2.12 g 1 s a.13 7 l b.19 j i.20 5j.w v.8 1.10 h 1d.t 34.6 1.1 1.1"
            + "1 l p.5 1.1 1.v e 93.i f 1.c 1.x 3g 27.pl 6e.5f 218.2o f.tr h.5 p.32y 5.g6 5a1.t 1cy.fs 7.u h.26 h.t"
            + " i.1b g.3 v.k 5.i c0.18 5v.1r 3k.22 5 1u.c 1s.1 1 s.4qf 8.yd 15.9 6w7.3 1.6 1.1 1.82 f t.2 2 e.3 8.a"
            + "z 1s4.2y 5.c 3.8 7.9 4me.2c 1.1y 1.1 2 2.1 2.3 1.b 1 1.6 1.1s 1.3 2.7 1.6 1.r 1.3 1.4 1 3.6 1.9f 2.o"
            + " 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.7 1f8.u 6.5 79.1p 42.18 a.6 g 8x.t i.17 dg.r 6c.t 2 dr.6 1.3 "
            + "1.1 1.e 1.5g 1n.1v 7 xg.3 1.q 1.1 1 2 1.9 1.3 1 1 6 4 1 1 1.2 1.1 1 2 1 1 1 1 1.1 1 2.3 1.6 1.3 1.3 "
            + "1 1.9 1.g 5.2 1.4 1.g 3es.wyn w.37d 6.65 2.4g1 e.5rk f.h9 1wi.f1 15u.3t6 5.38f";
        case "gc:Letter_Number": return
            "4j2.2 227.y 2.3 2v2 p.8 e.2 nfv.9 hu8.1g cs 8 3q.4 6cq.32";
        case "gc:Line_Separator": return
            "6co";
        case "gc:Lowercase_Letter": return
            "2p.p 1m 15.n 1.7 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.1 1 1 1 1 1 1 1 1.1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 1 1.2 2 1 2 3.1 4 2 3.2 2 2 1 1 2 1.1 1 2 3 1 2.1 2.2 6 2 2"
            + " 1 1 1 1 1 1 1 1.1 1 1 1 1 1 1 1 1 1.1 2 1 3 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1.6 2 2.1 1 4 1 1 1 1.1w 1.q 5d 1 3 3.2 i r.y 1.1 3.2 1 1 1 1 1 1 1 1 1 1 1 1.4 1 2 2.1 1f.1b 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 1 1 1 1 1 1.1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1c.14"
            + " 287.16 2.2 l4.5 1oi.8 1 39.17 1r.c 1.x 2u 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.8 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.8 8.5 a.7"
            + " 8.7 8.5 a.7 8.7 8.d 2.7 8.7 8.7 8.4 1.1 6 3.2 1.1 8.3 2.1 8.7 a.2 1.1 7m 3.1 3 r 4 4 2.1 8.3 4 1h 2"
            + "3v.1b 1 3.1 1 1 1 4 1.1 1.5 5 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 1 1 1.1 7 1 4 c.11 1 5 nwz 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 j 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 3r 1 1 1 1 1 1.2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1.7 1 1 2 1 1 1 1 4 1 2 1.2 1 1 1 1 1 1 1 1 1 1 5 5 1 1 1 1 1 1 1 4 1 2 3 1 1 1 1 1 q 3 mt.16 5.8 7."
            + "27 fnk.6 c.4 tl.p y5.13 3s.z 4b.a 1.e 1.6 1.1 1dv.1e 3h.l 27u.v gw0.v k2i.p q.6 1.h q.p q.3 1 1.6 1."
            + "a q.p q.p q.p q.p q.p q.p q.p q.p q.r s.o 1.5 q.o 1.5 q.o 1.5 q.o 1.5 q.o 1.5 1 1f8.9 1.j 6.5 1yv.x";
        case "gc:Mark": return
            "lc.33 7n.6 7b.18 1 1.1 1.1 1 20.a 1c.k g 2t.6 2.5 2.1 1.3 z u.q 2j.a 1m.8 9 o.3 1.8 1.2 1.4 17.2 1n."
            + "8 16.n 1.w 1i.2 1.h 1.6 a.1 t.2 1k 1.6 2.1 2.2 9 a.1 q 2.2 1k 1.4 4.1 2.2 3 u.1 3 b.2 1k 1.7 1.2 1.2"
            + " k.1 m.5 1.2 1k 1.6 2.1 2.2 7.2 a.1 u 1n.4 3.2 1.3 9 14.4 1j 1.6 1.2 1.3 7.1 b.1 t.2 1k 1.6 1.2 1.3 "
            + "7.1 b.1 f c.3 1j.1 1.6 1.2 1.3 9 a.1 t.2 1y 4.5 1 1.7 i.1 1p 2.6 c.7 2q 2.8 b.6 21.1 r 1 1 4.1 1d.j "
            + "1.1 5.a 1.z 9 2s.j n.3 4.2 1.2 2.6 3.3 d.b 1 a.3 jj.2 qa.3 s.2 t.1 u.1 1s.v 9 19.2 1 39.1 y 3a.b 4.b"
            + " 63.4 1l.9 1.s 2 1c.u 1d.4 1b.g 12.8 c.2 u.c 1k.d 1c.j 48.2 1.k 4 6 2.2 5i.1r k0.w 2da.2 3x 2o.v fe."
            + "5 2x.1 n9w.3 1.9 w.1 28.1 7k 3 4 n.4 4 2b.1 1e.h q.h d 12.7 p.c 18.3 1b.d 10 1v.d c 8.1 19.2 1e 1.2 "
            + "2.1 5.1 1 15.4 5.1 6k.7 1.1 fn4 kh.f g.f r1 6a 45.4 1ae.2 1.1 5.3 14.2 4 4l.1 fx.3 1t.4 8t.1 27.3 1y"
            + ".a 1d.3 3e.2 1h.e 15 2.1 a.3 19.a 7 1p.2 10.d g.1 18 c.2 1c.d 8.3 1.1 2k.b 6 2 4d.b l.3 1j.1 1.6 2.1"
            + " 2.2 9 a.1 2.6 3.4 1v.8 1 2 1.3 1.4 1 e.1 2a.h n 29.j 6j.6 2.8 r.1 2a.g 2y.c 2t.e 74.e 6t.5 1.1 2.3 "
            + "1 1.1 3x.6 2.6 3 s.9 14.6 1.3 8 9.a 1a.f b9.7 1.7 2a.l 1.d 3e.5 3 1.1 1.6 1 1u.4 1.1 1.4 9n.3 9.1 1 "
            + "1c.6 3.4 n 44l 6.e 8ug.h 1xc.4 1n.6 t4 1.1i 7.3 29 b.1 f57.1 3mp.19 2.m f2.4 3.5 8.7 2.6 u.3 44.2 1i"
            + "z.1i 4.1d 8 e m.4 1.e 11s.6 1.g 2.6 1.1 1.4 2s 4g.6 af 1p.3 e4.3 72.1 kg.6 31.6 gzhx.6n";
        case "gc:Math_Symbol": return
            "17 g.2 1p 1 19 4 11 v la en.2 56j d 13.2 d.2 3v 13.4 6 1w.4 5.1 4 2 2 7 v.1 2 1 v.7f w.1 2i u.o 14.5"
            + " d1 9 1i.7 33 9c.4 2.u a.f 74.3m m.1q 4.v 2.75 1c.k 2.5 1524 mw 1.2 4k g.2 1p 1 3n 6.3 2ox.1 13qp p "
            + "v p v p v p v p 4ks.1";
        case "gc:Modifier_Letter": return
            "j4.h 4.b e.4 7 1 3p 5 da 6e 4k.1 7h.1 4 v 9 3 4g 4n yc 3j fp 1cq 2z gz cw.5 4u.1q d y.10 j5 d g.c 2c"
            + "f.1 6p 5b d1 17.4 5 2p.1 2l.2 lxy yq.5 7i 36 s.1 3d.8 28 n 2x.2 3.1 d1 m 3t 30 l.1 2v.3 9 gli 19.1 1"
            + "k0.5 1.15 1.8 13n w ij4.3 e4.2 14.1 fa.c 1s.1 1 cng.3 1.6 1.1 9ip.1p 5l.6 q5 v3";
        case "gc:Modifier_Symbol": return
            "2m 1 1z 6 4 3 eh.3 c.d 5.6 1 1.g 39 e.1 zm 4l0 1.2 b.2 d.2 d.2 d.1 3a4.1 ndv.m 9.1 2v.1 r4 e.1 fuu.g"
            + " or 1 4i 1c7r.4";
        case "gc:Nonspacing_Mark": return
            "lc.33 7n.4 7d.18 1 1.1 1.1 1 20.a 1c.k g 2t.6 2.5 2.1 1.3 z u.q 2j.a 1m.8 9 o.3 1.8 1.2 1.4 17.2 1n."
            + "8 16.n 1.v 1j 1 4.7 4 3.6 a.1 t 1m 4.3 8 k.1 q 2.1 1l 4.1 4.1 2.2 3 u.1 3 b.1 1l 4.4 1.1 4 k.1 m.5 1"
            + " 1m 2 1.3 8 7.1 b.1 u 1p c 1e 3 1j 1.2 5.2 1.3 7.1 b.1 t 1m 2 6 5.1 k.1 s.1 1l.1 4.3 8 k.1 t 20 7.2 "
            + "1 2i 2.6 c.7 2q 2.8 b.6 21.1 r 1 1 1j.d 1.4 1.1 5.a 1.z 9 2u.3 1.5 1.1 2.1 p.1 4.2 g.3 d 2.1 6 f jj."
            + "2 qa.2 t.1 u.1 u.1 1s.1 1.6 8 2.a 9 19.2 1 39.1 y 3a.2 4.1 9 6.2 63.1 2 1m 1.6 1 1 2.7 6.9 2 1c.d 1."
            + "f 1d.3 1c 1.4 1 5 14.8 c.1 w.3 2.1 1.2 1k 1.1 3 1.2 1m.7 2.1 48.2 1.c 1.6 4 6 3.1 5i.1r k0.c 4 3.b 2"
            + "da.2 3x 2o.v fe.3 2z.1 n9w 4.9 w.1 28.1 7k 3 4 p.1 5 47.1 q.h d 12.7 p.a 1a.2 1c 2.3 2.1 13 1v.5 2.1"
            + " 2.1 c 8 1b 1f 1.2 2.1 5.1 1 16.1 8 6m 2 4 fn4 kh.f g.f r1 6a 45.4 1ae.2 1.1 5.3 14.2 4 4l.1 fx.3 1t"
            + ".4 8t.1 27.3 1y.a 1d.3 3f 1i.e 15 2.1 a.2 1d.3 2.1 7 1p.2 10.4 1.7 1q c.1 1g.8 a.3 2 2n.2 2 1.1 6 2 "
            + "4d 3.7 l.1 1l.1 3 11.6 3.4 1y.5 d 1 1 e.1 2d.7 2.2 1 n 2c.5 1 4.1 1.1 6m.3 6.1 1.1 r.1 2d.7 2 1.1 2y"
            + " 1 2.5 1 2t 1 2.3 1.4 77.8 1.1 74.1 1 4 40.3 2.1 4 w.9 14.5 2.3 8 9.5 2.2 1a.c 1.1 ba.6 1.5 1 2a.l 2"
            + ".6 1.1 1.1 3e.5 3 1.1 1.6 1 20.1 3 1 9n.1 b.1 1g.4 5 1 n 44l 6.e 8ug.b 3.2 1xc.4 1n.6 t4 1r.3 29 f5k"
            + ".1 3mp.19 2.m f4.2 h.7 2.6 u.3 44.2 1iz.1i 4.1d 8 e m.4 1.e 11s.6 1.g 2.6 1.1 1.4 2s 4g.6 af 1p.3 e4"
            + ".3 72.1 kg.6 31.6 gzhx.6n";
        case "gc:Number": return
            "1c.9 3c.1 5 2.2 141.9 3q.9 5i.9 bg.9 3a.9 4.5 30.9 3a.9 3a.9 2.5 32.c 37.9 8.6 2v.9 2w.6 7.i 31.9 2o"
            + ".9 3a.9 1y.j 7g.9 1y.9 jz.j oh.2 6n.9 6.9 m.9 8c.9 3k.a 4l.9 6.9 52.9 2e.9 3q.9 6.9 t2 3.5 6.9 5i.1e"
            + " 2.4 k6.1n 26.l hi.t 12h ll p.8 e.2 9j.3 3u.9 u.7 1.e w.9 13.e msg.9 58.9 8w.5 4a.9 12.9 5i.9 m.9 2e"
            + ".9 ba.9 geu.9 dp.18 c.1k h.1 9h.q 10.3 t 8 3q.4 5m.9 q6.7 p.6 13.8 23.4 m.5 4g.1 2.f 2.19 1s.8 1g.1 "
            + "u.2 23.4 2w.7 o.7 15.6 96.5 1c.9 6.9 7q.u 4e.9 16.3 34.6 3q.t 3k.9 1o.9 40.9 7.j 6z.9 9i.9 3a.9 ae.9"
            + " 2u.9 6.j 24.b bo.i 2l.9 ie.9 2e.s 6b.9 1y.9 bq.9 2u.k tn.32 c01.9 1t2.9 2e.9 3q.9 1.6 em.9 7a.m imx"
            + ".9 152.j c.j 30.o ut.1d 1ts.9 bq.9 dy.9 6v.9 jw.8 3k.9 lz.1m 1.2 1.3 24.18 1.e qq.c 25f.9";
        case "gc:Open_Punctuation": return
            "14 1e v 2wu 1 1ge 1vi 3 12 1j f hm 1 u u6 1 1 1 1 1 1 28 w 1 1 1 1 b8 1 1 1 1 1 1 1 1 1 1 1s 1 x th "
            + "1 1 1 p i 1 1 1 bw 1 1 1 1 3 1 1 1 2 14ip 5z t 1 1 1 1 1 1 1 3 h 1 1 4q 1e v 3 2";
        case "gc:Other": return
            "0.v 2n.w d ju.1 6.3 7 1 k b1 12.1 1e.1 3 1j.7 r.3 6.g m 5c 1c.1 1n.1 2t.d 1n.1 1d.1 f s.1 1 b.4 v.7 "
            + "23 4h 8.1 2.1 m 7 1.2 4.1 9.1 2.1 4.7 1.3 2 5.1 p.1 3 6.3 2.1 m 7 2 2 2.1 1 5.3 2.1 3.2 1.6 4 1.6 h."
            + "9 3 9 3 m 7 2 5.1 a 3 3.1 1.e 4.1 c.6 7 3 8.1 2.1 m 7 2 5.1 9.1 2.1 3.6 3.3 2 5.1 i.9 2 6.2 3 4.2 2 "
            + "1 2.2 2.2 3.2 c.3 5.2 3 4.1 1.5 1.d l.4 d 3 n g.1 9 3 4.6 2 3.1 1.1 4.1 a.6 m 3 n a 5.1 9 3 4.6 2.5 "
            + "2 4.1 a 3.b d 3 1f 3 6.3 g.1 q 3 i.2 o 9 1.1 7.2 1.3 6 1 8.5 a.1 3.b 1m.3 t.10 2 1 5 o 1 n.1 5 1 7 a"
            + ".1 4.v 20 10.3 13 10 f d.10 5i 1.4 1.1 ah 4.1 7 1 4.1 15 4.1 x 4.1 7 1 4.1 f 1l 4.1 1v.1 w.2 q.5 2e."
            + "1 6.1 il.2 2h.6 m.8 o.8 k.b d 3 2.b 2m.1 a.5 a.5 e b.5 2h.6 17.4 1y.9 v c.3 c.3 1.2 16.1 5.a 18.3 q."
            + "5 b.2 1q.1 1t t.1 b.5 a.5 e.1 v.1c 25 4m.7 1o.2 f.2 1q.4 17.1 b.7 17.4 eu.1 6.1 12.1 6.1 8 1 1 1 v.1"
            + " 1h f e.1 6 j.1 3 9 b.4 q.4 1d.f 2.1 r d.2 x.e x.e 3w.3 ii.l b.k 1ec.1 w 9p.4 19 1.4 1.1 1k.6 2.d o."
            + "8 7 7 7 7 7 7 7 7 3i.x q 2h.b 5y.p 28 2e.1 2v.4 17 2m 2e.8 1c mlp.2 1j.8 9o.j 54.7 5q.1 2 1 8.k 1n.2"
            + " a.5 1k.7 1y.7 c.5 38.a u.2 26 b.3 x 1j.8 e.1 a.1 2v.n s.9 6.1 6.1 6.8 7 7 1o.3 3i.1 a.5 8mc.b n.3 1"
            + "d.6ir a6.1 2y.11 7.b 5.4 q 5 1 2 2 3h.f cd.1 1i.6 1.v 16.5 1f j 4.3 5 3r.3 5a.2 6.1 6.1 6.1 3.2 7 7."
            + "c 2.1 c q j 2 f.1 e.x 3f.4 3.3 19.2 2g d.2 1.1a 1a.3l t.2 1d.e s.3 10.8 u.4 17.4 u 11.3 e.15 4e.1 a."
            + "5 10.3 10.3 14.7 1g.a c f 7 2 b f 7 2.2 1g.b 8n.8 m.9 8.n 6 16 9.1w 6.1 1 18 2.2 1.1 n 20.7 9.1b j 2"
            + ".4 x.2 r.4 1.1r 1k.3 k.1 1e 2.4 8 3 t.1 3.3 a.6 9.6 1s.v 13.3 c.8 1i.2 t.1 r.4 q.6 4.b 7.27 21.1i 1f"
            + ".c 1f.6 1a.7 a.5 12.2 t.7 2.5r v 16 3.1 2.f 3.1i 18.7 16.l q.11 s.j n.8 26.3 10.8 1q 5.c p.6 a.5 1h "
            + "i.7 13.8 2o k.a i 1b.1p 7 1 4 f b.5 1n.4 a.5 4 8.1 2.1 m 7 2 5 a.1 2.1 3.1 1.5 1.4 7.1 7.2 5.a a 1.1"
            + " 1 12 a 1.1 1 4 a 2.7 2.s 2k 5.t 20.7 a.4l 1i.1 12.x 1x.a a.5 d.i 1m.5 a.5 k.r r.1 f.3 n.54 1o.2r 2b"
            + ".b 8.1 1.1 8 2 u 2.1 c.8 a.1x 8.1 1a.1 b.q 20.7 2b.c 21.6 a.51 y.d a.5 9 19 e.9 t.2 w.1 m e.20 7 2 1"
            + "8.2 1 2 9.7 a.5 6 2 11 2 6.6 a.8l p.6 h 15.2 t.2c 1.e 1e.c pn.2t 33 5.a 5g.217 2r.c ts.f m.9 32z.4 g"
            + "7.5a0 1m.1c5 ft.6 v a.3 29 a.5 u.1 6.9 1y.9 a 7 l.4 j.bz 1m.5h 2j.2s 23.3 1l.6 h.1r 5.a 2.d 4qg.7 ye"
            + ".14 a.6w6 4 7 2 83.e 1.s 3.1 1.d 4.7 b0.1s3 2z.4 d.2 9.6 a.1 4.31b 6y.5 c4.23 1a.1 n.8 38.1n 6u.9 13"
            + ".1 22.7 34.k 1y.3d k.b k.b 2f.8 p.3q 2d 1z 2.1 1.1 2.1 4 c 1 7 1t 4.1 8 7 s 4 5 1.2 7 9g.1 84.1 ji.e"
            + " 5 f.un v.5 6.5w 7 h.1 7 2 5.4 1q.w 1.33 19.2 e.1 a.3 2.8v v.g 1m.4 1.cv 16.5x 17.3 1.db 7 4 2 f 5h."
            + "1 g.14 24.3 a.3 2.ls 1w.23 1p.5d 4 r 2 1.1 1 a 4 1 1.5 1.3 1 1 1 3 2 1.1 1 1 1 1 1 2 1.1 4 7 4 4 1 a"
            + " h.4 3 5 h.1f 2.7h 18.3 2s.b f.1 f f 11.9 4u.1j t.c 18.3 9.6 2.d 6.49 rc.3 h.2 d.2 3b.3 2n.5 c.3 1.e"
            + " c.3 1k.7 a.5 14.7 u.1 c.3 2.1p 9g.b e.1 d.2 a.4 1k.6 f.1 b.5 9.6 43 2u.sl wyo.v 37e.5 66.1 4g2.d 5r"
            + "l.e ha.1wh f2.15t 3t7.4 38g.f9e7 6o.47bj";
        case "gc:Other_Letter": return
            "4q f 74 4.3 5s mz.q 4.3 19.v 1.9 z.1 1.2q 1 o.1 a.2 2 g 1.t t.2g b o.w l.l 16.o 7.a 5.n 1.5 h.14 1n."
            + "1h 3 i 7.9 g.e 4.7 2.1 2.l 1.6 1 3.3 3 g d.1 1.2 e.1 a 8.5 4.1 2.l 1.6 1.1 1.1 1.1 v.3 1 j.2 g.8 1.2"
            + " 1.l 1.6 1.1 1.4 3 i f.1 n b.7 2.1 2.l 1.6 1.1 1.4 3 u.1 1.2 f h 1.5 3.2 1.3 3.1 1 1.1 3.1 3.2 3.b m"
            + " 1g.7 1.2 1.m 1.f 3 q.2 2 2.1 u 4.7 1.2 1.m 1.9 1.4 3 v.1 1.1 f.1 h.8 1.2 1.14 2 g 5.2 8.2 o.5 5.h 3"
            + ".n 1.8 1 2.6 1m.1b 1.1 c.5 1n.1 1 1.4 1.n 1 1.9 1.1 9 2.4 n.3 w 1r.7 1.z r.4 37.16 k g.5 4.3 3 3.1 7"
            + ".2 4.c c 35.94 1.3 2.6 1 1.3 2.14 1.3 2.w 1.3 2.6 1 1.3 2.e 1.1k 1.3 2.1u 11.f 35.h7 2.g 1.p 5.22 6."
            + "7 7.h d.i e.h e.c 1.2 f.1f 14 1v.y 1.1g 7.4 2.x 1 5.1x a.u 1d.t 2.4 b.17 4.p 1i.m 9.1g 4w.1a h.7 1i."
            + "t d.1 a.17 q.z 15.2 a.t 35.3 1.5 1.1 3 u2.3 2d3.1j o.m 9.6 1.6 1.6 1.6 1.6 1.6 1.6 1.6 fb 1h 4.2d 8 "
            + "1.2h 4 5.16 1.2l h.v 1c.f e8.533 1s.g7o 1.vq 1v.13 8.7f 4.f a.1 1u 1d.1x 4p 2v 3.6 1.2 1.3 1.m t.1f "
            + "e.1d 1q.5 3 1.1 b.r a.m p.s 7.1a 19.4 2.8 a.4 1.14 n.2 1.7 k.f 1.5 3 3.1d 1 3.1 2.4 2 1 o.1 3.a 7 e."
            + "5 2.5 2.5 9.6 1.6 41.y t.8mb c.m 4.1c 6is.a5 2.2x 1v 1.9 1.c 1.4 1 1.1 1.1 1.2z x.a2 i.1r 2.1h 14.b "
            + "38.4 1.3q 2x.9 1.18 2.u 3.5 2.5 2.5 2.2 z.b 1.p 1.i 1.1 1.e 2.d y.3e at.s 3.1c 1b.v d.j 1.7 6.11 a.t"
            + " 2.z 4.7 3k.25 2q.13 8.1f 2k.1f c.8m 9.l a.7 48.5 2 1.17 1.1 3 2.m a.m 9.u 1t.i 1.1 a.l a.p 1y.1j 6."
            + "1 1s f.3 1.2 1.s 16.s 3.s z.7 1.r r.1h a.l a.i d.h 32.20 53.z 12.3 1 8g.15 6.1 g.2 1n.s a 8.l 16.h 1"
            + "a.k r.m c.1g 1l.1 2 d.18 w.o q.z t 2 8.y 3 c.1b e.3 l 1 z.h 1.o j.1 1r.6 1 1.3 1.e 1.9 7.1a 12.7 2.1"
            + " 2.l 1.6 1.1 1.4 3 i c.4 u.9 1 2 1.11 1 p 1 18.1g i.3 k.2 u.1b k.1 1 54.1a 15.3 10.1b k 1n.16 d 1z.q"
            + " 11.6 55.17 5v.7 2 2.7 1.1 1.n f 1 2m.7 2.12 g 1 s a.13 7 l b.19 j i.20 5j.w v.8 1.10 h 1d.t 34.6 1."
            + "1 1.11 l p.5 1.1 1.v e 93.i f 1.c 1.x 3g 27.pl 6e.5f 218.2o f.tr h.5 p.32y 5.g6 5a1.t 1cy.fs 7.u h.2"
            + "6 h.t i.1b 1f.k 5.i c3.13 b9.22 5 4v.4qf 8.yd 15.9 6wn.82 f t.2 2 e.3 8.az 1s4.2y 5.c 3.8 7.9 6sw dx"
            + ".18 x 8x.t i.17 dg.q 6d.t 2 dr.6 1.3 1.1 1.e 1.5g 117.3 1.q 1.1 1 2 1.9 1.3 1 1 6 4 1 1 1.2 1.1 1 2 "
            + "1 1 1 1 1.1 1 2.3 1.6 1.3 1.3 1 1.9 1.g 5.2 1.4 1.g 3es.wyn w.37d 6.65 2.4g1 e.5rk f.h9 1wi.f1 15u.3"
            + "t6 5.38f";
        case "gc:Other_Number": return
            "4y.1 5 2.2 1th.5 ag.5 3c.2 3p.6 61.6 h.8 c1.9 tx.j vn.9 dc 1at 3.5 6.9 5i.f 15 k6.1n 26.l hi.t 12h w"
            + "k.3 3u.9 u.7 1.e w.9 13.e n74.5 hjl.18 1t.3 h.1 9h.q 10.3 110.7 p.6 13.8 23.4 m.5 4g.1 2.f 2.19 1s.8"
            + " 1g.1 u.2 23.4 2w.7 o.7 15.6 96.5 9s.u 4e.9 16.3 34.6 3q.j aj.j 11h.1 by.8 o7.i nn.k ex2.6 m6.m js9."
            + "j c.j 30.o 47i.8 pt.1m 1.2 1.3 24.18 1.e qq.c";
        case "gc:Other_Punctuation": return
            "x.2 1.2 2 1 1.1 a.1 3.1 r 1w 5 e.1 7 ji 8 cy.5 15 1i 2 2 18.1 k.1 1.1 d 1.2 22.3 2u 17.d 6h.2 1i.e v"
            + " 79.1 a 3w 3c 3d au c a7 2i a.1 4o.e 1 34 22.4 4.1 33.5 4r h0.8 lh 3g.2 1z.1 4d.2 1.2 11.5 1.3 8p.1 "
            + "60.1 3k.6 1.5 4g.1 a.6 s.2 3g.3 1n.4 1q.1 1s.7 b n6.1 8.7 8.8 2.3 2.2 3.a 1 1.9 2hm.3 1.1 34 3z.1 4."
            + "2 2 2.8 1.1 1 2.1 a.4 1.9 2.3 1 1.c 2.2 bw.2 1l 59 mwy.1 7h.2 2r a 37.5 ak.3 2e.1 14.2 1 1d.1 1b 2p."
            + "c g.1 3g.3 3i.1 g.1 6x g84.6 2 m k.1 2.3 3.2 1.3 7.2 6 1.1 45.2 1.2 2 1 1.1 a.1 3.1 r 10 2.1 be.2 ik"
            + " 1c bi kn 5j v 7k.8 12 34.6 1u.6 2h.3 qg.4 18.3 59.6 31.1 1.3 3i.3 1c.1 27.3 4 d 1.2 2g.5 2z 8a.1 1."
            + "1 36.4 a.1 1 2w 6y.m 2x.2 s.c 24 3m.2 70 7c.2 4b 2k.7 2b.2 1.4 2l.9 5z 2n.4 16.1 hx.1 22.c 4v vk.4 2"
            + "9o.1 bjv.1 3p 1t.4 8 fc.2 87.3 93 f5o 5wn.4 29f ny.1";
        case "gc:Other_Symbol": return
            "4m 2 4 1 r5 7e.1 3j.1 5q a j.1 6v eb ad 3m.5 1 3o 5r 15 av.2 f 1.2 2.5 k 1 1 3p.7 1.5 1.1 5.3 5h.1 k"
            + "w.9 k3 k2 4d.x 9t.9 9.8 137.1 1.3 1.1 a 1.1 6.5 1 1 1 4 b.1 e 1.1 1 1m.1 9.4 2.3 1.1 1.1 1.6 1.u 2.1"
            + " 1 1.u 7g.7 4.j 2.6 2.28 1.t p.13 6.1z m.a 29.25 m.52 1.8 1.1h 8.32 1.6v 18.17 1s.73 e8.1b l.1 6.12 "
            + "2.v 1.2w 6d.5 9x.1 1a.p 1.2g c.5x q.f 4 d.1 c l.1 6.1 9c.1 4.9 w.11 9 g.u b.t 8 f.v a.12 f.8v 534.1r"
            + " h3k.1i o1.3 a.1 1 fx.2 gcm.f 3j 19.2 dg 3 4.1 d.1 8p.8 1l.g 2.2 1.c 3 1b.18 1a2.1 gf 2gm 1p1.7 4.g "
            + "eve.3 5 g2e 31f.6n g.c3 4c.37 1o.6t a.12 2.1n 5.2 m.1 7.t 4.1o l.1t 3 56.2e x5.e7 1j.3 1e.7 1.d 1.1 "
            + "1c8 28s 3l k1.17 4.2r c.e 2.e 1.e 1.10 n.4g 1k.s d.17 4.8 7.1 e.5 4a.6y 5.k7 4.g 3.c 3.3a 4.2m 6.b 4"
            + " f.b 4.1j 8.9 6.13 8.t 2.b 4.1 1q.9f c.d 2.c 3.9 5.1j 7.e 2.a 6.8 7.42 1.2j";
        case "gc:Paragraph_Separator": return
            "6cp";
        case "gc:Private_Use": return
            "188w.4xr jpc0.1ekd 2.1ekd";
        case "gc:Punctuation": return
            "x.2 1.5 1.3 a.1 3.1 q.2 1 r 1 z 5 3 a.1 3 3 ji 8 cy.5 15.1 1f 1 2 2 18.1 k.1 1.1 d 1.2 22.3 2u 17.d "
            + "6h.2 1i.e v 79.1 a 3w 3c 3d au c a7 2i a.1 4o.e 1 11.3 1z 22.4 4.1 33.5 4r h0.8 47 h9 18.1 26.2 1z.1"
            + " 4d.2 1.2 11.a 8p.1 60.1 3k.6 1.5 4g.1 a.6 s.2 3g.3 1n.4 1q.1 1s.7 b n0.n 8.j 1.c 1.b u.1 e.1 hl.3 t"
            + ".1 u5.d 27.1 v.9 b7.l 1r.3 w.1 l7.3 1.1 34 3z.1a 1.v 2.b bn.2 4.9 2.b g c 2q 2i mwy.1 7h.2 2r a 37.5"
            + " ak.3 2e.1 14.2 1 1d.1 1b 2p.c g.1 3g.3 3i.1 g.1 6x g2a.1 5s.9 m.y 1.d 1 4 1.1 45.2 1.5 1.3 a.1 3.1 "
            + "q.2 1 r 1 1.6 be.2 ik 1c bi kn 5j v 7k.8 12 34.6 1u.6 2h.3 cx 8u 4n.4 18.3 59.6 31.1 1.3 3i.3 1c.1 2"
            + "7.3 4 d 1.2 2g.5 2z 8a.1 1.1 36.4 a.1 1 2w 6y.m 2x.2 s.c 24 3m.2 70 7c.2 4b 2k.7 2b.2 1.4 2l.9 5z 2n"
            + ".4 16.1 hx.1 22.c 4v vk.4 29o.1 bjv.1 3p 1t.4 8 fc.2 87.3 93 f5o 5wn.4 29f ny.1";
        case "gc:Separator": return
            "w 3j 4bj 1vj.a t.1 5 1b 334";
        case "gc:Space_Separator": return
            "w 3j 4bj 1vj.a 10 1b 334";
        case "gc:Spacing_Mark": return
            "1s3 1j 2.2 8.3 1.1 1e.1 1m.2 6.1 2.1 a 17 1m.2 1u 1m.2 8 1.1 1h.1 1m 1 6.1 2.1 a 2u.1 1.1 3.2 1.2 a "
            + "15.2 1p.3 1p.1 1m 1.4 2.1 1.1 9.1 s e.1 1m.2 5.2 1.2 a 16.1 23.2 6.7 i.1 96.1 1r 4r.1 4 6 2.1 p.1 a."
            + "2 2.6 l.1 2.5 2 a.2 1a0 u 3l 7.7 1.1 9m.3 2.2 4.1 1.5 68.1 1m 1 9 1.1 8.5 41 1c 5 1.4 1.1 1p u 4.1 2"
            + " 1o 2.2 1 3.1 1c.7 8.1 4r l 3sm.1 noz.1 2 2g.1 1e.f 3y.1 1b 1c.1 4.1 2.2 32.1 2.1 o 19 1 31 2.1 5 6l"
            + ".1 1.1 1.1 1 jrn 1 3j 19.2 4.1 37 o.1 1n 1c.2 9.1 d 2l.2 3.1 1 4q.2 v.1 1m.1 1.3 2.1 2.2 9 a.1 2c.2 "
            + "7 2 1.3 1.1 1 2t.2 8.1 3 2y.2 6 1.3 2 6l.2 6.3 2 35.2 8.1 1 31 1.1 6 2v 1.1 4 79.2 9 6v.5 1.1 4 2 1 "
            + "3y.2 8.3 4 2c t.1 1q bb e 2y 7 2 5x.4 4.1 1 9q.1 c 1c.1 8.1 1 d0o.2 2sk.1i 2w.1 j8z.1 6.5";
        case "gc:Symbol": return
            "10 6 g.2 v 1 r 1 z.4 1.1 2 1.3 2 3 u v cq.3 c.d 5.6 1 1.g 39 e.1 34 3v 7e.2 3a.2 2 2.1 5q a j.1 6v 7"
            + ".1 3s a1.1 6.1 6t 3i 3m.7 3o 5r 15 5h 5d.2 f 1.2 2.5 k 1 1 3p.7 1.5 1.1 5.3 5h.1 kw.9 k3 a5 9w 4d.x "
            + "9t.9 9.8 u8 1.2 b.2 d.2 d.2 d.1 1x d 13.2 d.2 j.w 1r.1 1.3 1.1 a 1.2 5.5 1 1 1 4 b.1 4.4 5.3 1 1m.1 "
            + "4.af 4.s 2.72 m.a 29.25 m.h3 18.1c 2.u a.b6 m.1q 4.v 2.ad 2.v 1.2w 6d.5 9x.1 1a.p 1.2g c.5x q.f 4 d."
            + "1 c l.1 6.1 2j.1 6r.1 4.9 w.11 9 g.u b.t 8 f.v a.12 f.8v 534.1r h3k.1i ft.m 9.1 2v.1 4d.3 a.3 fx.2 6"
            + "9 e.1 fr1 3s.g al.f 3j 18.3 2q 1.2 2 4a 6 g.2 v 1 r 1 3l.6 1.6 d.1 8p.8 1l.g 2.2 1.c 3 1b.18 1a2.1 g"
            + "f jp.1 1wv 1p1.s eve.3 5 g2e 31f.6n g.c3 4c.37 1o.6t a.12 2.1n 5.2 m.1 7.t 4.1o l.1t 3 56.2e oa p v "
            + "p v p v p v p 1o.e7 1j.3 1e.7 1.d 1.1 1c8 bz 1ws 3 3h ch.1 7i.17 4.2r c.e 2.e 1.e 1.10 n.4g 1k.s d.1"
            + "7 4.8 7.1 e.5 4a.rb 4.g 3.c 3.3a 4.2m 6.b 4 f.b 4.1j 8.9 6.13 8.t 2.b 4.1 1q.9f c.d 2.c 3.9 5.1j 7.e"
            + " 2.a 6.8 7.42 1.2j";
        case "gc:Titlecase_Letter": return
            "cl 2 2 12 5ud.7 8.7 8.7 c f 1b";
        case "gc:Unassigned": return
            "oo.1 6.3 7 1 k b1 12.1 1e.1 3 1j.7 r.3 6.a 7i 1o.1 2t.d 1n.1 1d.1 f s.1 1 b.4 v 2.4 6l 8.1 2.1 m 7 1"
            + ".2 4.1 9.1 2.1 4.7 1.3 2 5.1 p.1 3 6.3 2.1 m 7 2 2 2.1 1 5.3 2.1 3.2 1.6 4 1.6 h.9 3 9 3 m 7 2 5.1 a"
            + " 3 3.1 1.e 4.1 c.6 7 3 8.1 2.1 m 7 2 5.1 9.1 2.1 3.6 3.3 2 5.1 i.9 2 6.2 3 4.2 2 1 2.2 2.2 3.2 c.3 5"
            + ".2 3 4.1 1.5 1.d l.4 d 3 n g.1 9 3 4.6 2 3.1 1.1 4.1 a.6 m 3 n a 5.1 9 3 4.6 2.5 2 4.1 a 3.b d 3 1f "
            + "3 6.3 g.1 q 3 i.2 o 9 1.1 7.2 1.3 6 1 8.5 a.1 3.b 1m.3 t.10 2 1 5 o 1 n.1 5 1 7 a.1 4.v 20 10.3 13 1"
            + "0 f d.10 5i 1.4 1.1 ah 4.1 7 1 4.1 15 4.1 x 4.1 7 1 4.1 f 1l 4.1 1v.1 w.2 q.5 2e.1 6.1 il.2 2h.6 m.8"
            + " o.8 k.b d 3 2.b 2m.1 a.5 a.5 q.5 2h.6 17.4 1y.9 v c.3 c.3 1.2 16.1 5.a 18.3 q.5 b.2 1q.1 1t t.1 b.5"
            + " a.5 e.1 v.1c 25 4m.7 1o.2 f.2 1q.4 17.1 b.7 17.4 eu.1 6.1 12.1 6.1 8 1 1 1 v.1 1h f e.1 6 j.1 3 9 2"
            + "t c.1 r d.2 x.e x.e 3w.3 ii.l b.k 1ec.1 w 9p.4 19 1.4 1.1 1k.6 2.d o.8 7 7 7 7 7 7 7 7 3i.x q 2h.b 5"
            + "y.p 28 2e.1 2v.4 17 2m 2e.8 1c mlp.2 1j.8 9o.j 54.7 5q.1 2 1 8.k 1n.2 a.5 1k.7 1y.7 c.5 38.a u.2 26 "
            + "b.3 x 1j.8 e.1 a.1 2v.n s.9 6.1 6.1 6.8 7 7 1o.3 3i.1 a.5 8mc.b n.3 1d.3 6su.1 2y.11 7.b 5.4 q 5 1 2"
            + " 2 3h.f cd.1 1i.6 1.v 16.5 1f j 4.3 5 3r.1 1 5a.2 6.1 6.1 6.1 3.2 7 7.9 5.1 c q j 2 f.1 e.x 3f.4 3.3"
            + " 19.2 2g d.2 1.1a 1a.3l t.2 1d.e s.3 10.8 u.4 17.4 u 11.3 e.15 4e.1 a.5 10.3 10.3 14.7 1g.a c f 7 2 "
            + "b f 7 2.2 1g.b 8n.8 m.9 8.n 6 16 9.1w 6.1 1 18 2.2 1.1 n 20.7 9.1b j 2.4 x.2 r.4 1.1r 1k.3 k.1 1e 2."
            + "4 8 3 t.1 3.3 a.6 9.6 1s.v 13.3 c.8 1i.2 t.1 r.4 q.6 4.b 7.27 21.1i 1f.c 1f.6 1a.7 a.5 12.2 t.7 2.5r"
            + " v 16 3.1 2.f 3.1i 18.7 16.l q.11 s.j n.8 26.3 10.8 1w.9 1.1 p.6 a.5 1h i.7 13.8 2o k.a i 1b.1p 7 1 "
            + "4 f b.5 1n.4 a.5 4 8.1 2.1 m 7 2 5 a.1 2.1 3.1 1.5 1.4 7.1 7.2 5.a a 1.1 1 12 a 1.1 1 4 a 2.7 2.s 2k"
            + " 5.t 20.7 a.4l 1i.1 12.x 1x.a a.5 d.i 1m.5 a.5 k.r r.1 f.3 n.54 1o.2r 2b.b 8.1 1.1 8 2 u 2.1 c.8 a.1"
            + "x 8.1 1a.1 b.q 20.7 2b.c 21.6 a.51 y.d a.5 9 19 e.9 t.2 w.1 m e.20 7 2 18.2 1 2 9.7 a.5 6 2 11 2 6.6"
            + " a.8l p.6 h 15.2 t.2c 1.e 1e.c pn.2t 33 5.a 5g.217 2r.c uu.9 32z.4 g7.5a0 1m.1c5 ft.6 v a.3 29 a.5 u"
            + ".1 6.9 1y.9 a 7 l.4 j.bz 1m.5h 2j.2s 23.3 1l.6 h.1r 5.a 2.d 4qg.7 ye.14 a.6w6 4 7 2 83.e 1.s 3.1 1.d"
            + " 4.7 b0.1s3 2z.4 d.2 9.6 a.1 8.317 6y.5 c4.23 1a.1 n.8 38.1n 6u.9 13.1 5e.k 1y.3d k.b k.b 2f.8 p.3q "
            + "2d 1z 2.1 1.1 2.1 4 c 1 7 1t 4.1 8 7 s 4 5 1.2 7 9g.1 84.1 ji.e 5 f.un v.5 6.5w 7 h.1 7 2 5.4 1q.w 1"
            + ".33 19.2 e.1 a.3 2.8v v.g 1m.4 1.cv 16.5x 17.3 1.db 7 4 2 f 5h.1 g.14 24.3 a.3 2.ls 1w.23 1p.5d 4 r "
            + "2 1.1 1 a 4 1 1.5 1.3 1 1 1 3 2 1.1 1 1 1 1 1 2 1.1 4 7 4 4 1 a h.4 3 5 h.1f 2.7h 18.3 2s.b f.1 f f "
            + "11.9 4u.1j t.c 18.3 9.6 2.d 6.49 rc.3 h.2 d.2 3b.3 2n.5 c.3 1.e c.3 1k.7 a.5 14.7 u.1 c.3 2.1p 9g.b "
            + "e.1 d.2 a.4 1k.6 f.1 b.5 9.6 43 2u.sl wyo.v 37e.5 66.1 4g2.d 5rl.e ha.1wh f2.15t 3t7.4 38g.f974 1.t "
            + "2o.3j 6o.1e6n 1eke.1 1eke.1";
        case "gc:Uppercase_Letter": return
            "1t.p 2t.m 1.6 x 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 1 1 1 1 1 1 1 2 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.1 1 1 3.1 1 1.1 1.2 2.3 1.1 1.2 3.1 1.1 1 1 1.1 1 2 1.1 1.2 1 1.1 "
            + "3 7 2 2 2 1 1 1 1 1 1 1 2 1 1 1 1 1 1 1 1 2 2 1.2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 7.1 1.1 2 1.3 1 1 1 1 81 1 3 8 6 1.2 1 1.1 1.g 1.8 z 2.2 3 1 1 1 1 1 1 1 1 1 1 1 5 2 1.1 2.1"
            + "e 1c 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.1 1 1 1"
            + " 1 1 1 2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 2.11 289.11 1 5 k2.2d 1oz 6.16 2.2 8w 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9.7 8.5 a.7 8"
            + ".7 8.5 b 1 1 1 8.7 20.3 c.3 c.3 c.4 b.3 7a 4 3.2 2.2 2 3.4 6 1 1 1.3 2.3 a.1 5 1p 22k.1b 1c 1.2 2 1 "
            + "1 1.3 1 2 8.2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 8 1 4 nyl 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 j 1 1 1 1 1 1 1 1 1 1 1 1 1 3r 1 1"
            + " 1 1 1 1 3 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 a 1 1.1 1 1 1 1 4 1 2 1 3 1 1"
            + " 1 1 1 1 1 1 1 1.4 1.4 1 1 1 1 1 1 1 1.3 1 1.1 3 5 1 1 1 o h7v.p xx.13 3s.z 4c.a 1.e 1.6 1.1 1d6.1e "
            + "4d.l 27u.v gw0.v k2o.p q.p q.p q 1.1 2 2.1 2.3 1.7 q.p q.1 1.3 2.7 1.6 r.1 1.3 1.4 1 3.6 r.p q.p q.p"
            + " q.p q.p q.p u.o x.o x.o x.o x.o x 3ed.x";
        default: return null;
        }
    }

    private static String scSet(String name) {
        switch (name) {
        case "sc:Adlam": return
            "2olc.23 4.9 4.1";
        case "sc:Ahom": return
            "1j40.q 2.e 4.m";
        case "sc:Anatolian_Hieroglyphs": return
            "1s00.g6";
        case "sc:Arabic": return
            "16o.4 1.5 1.d 1.2 1.v 1.9 b.p 1.2z 1.x 28.1b 6o.u 1.1 5.22 1.s 1bv4.36 g.a2 2.27 2.1h 7 w.f 34.4 1.3"
            + "q 31f.u 1v.2 1j.3 181s.3 1.q 1.1 1 2 1.9 1.3 1 1 6 4 1 1 1.2 1.1 1 2 1 1 1 1 1.1 1 2.3 1.6 1.3 1.3 1"
            + " 1.9 1.g 5.2 1.4 1.g 1g.1";
        case "sc:Armenian": return
            "10x.11 2.1d 2.2 1chv.4";
        case "sc:Avestan": return
            "1gqo.1h 3.6";
        case "sc:Balinese": return
            "5c0.24 1.1d";
        case "sc:Bamum": return
            "www.2f 124o.fs";
        case "sc:Bassa_Vah": return
            "1zo0.t 2.5";
        case "sc:Batak": return
            "5hc.1f 8.3";
        case "sc:Bengali": return
            "1vk.3 1.7 2.1 2.l 1.6 1 3.3 2.8 2.1 2.3 8 4.1 1.4 2.o";
        case "sc:Bhaiksuki": return
            "1k3k.8 1.18 1.d a.s";
        case "sc:Bopomofo": return
            "kq.1 93t.16 34.v";
        case "sc:Brahmi": return
            "1hq8.25 4.z 9";
        case "sc:Braille": return
            "7wg.73";
        case "sc:Buginese": return
            "54w.r 2.1";
        case "sc:Buhid": return
            "4lc.j";
        case "sc:Canadian_Aboriginal": return
            "3y8.hr fk.1x 1ewq.f";
        case "sc:Carian": return
            "1f34.1c";
        case "sc:Caucasian_Albanian": return
            "1flc.1f b";
        case "sc:Chakma": return
            "1hxc.1g 1.h";
        case "sc:Cham": return
            "xkw.1i 9.d 2.9 2.3";
        case "sc:Cherokee": return
            "3vk.2d 2.5 twy.27";
        case "sc:Chorasmian": return
            "1ho0.r";
        case "sc:Common": return
            "0.1s q.5 q.1a 1.e 1.4 n v ch.12 5.4 2.j 38 9 6 1 hp 6 e 3 w 4c ec 3l.1 yh b9.3 82 167.2 1z.1 5n.1 1 "
            + "y5 d 7.3 1.5 1.2 2 lh.b 2.2e 1.a 3.a 1.e h.w 1r.11 1.2 2.5 1.q 1.g 15.2 4.ih m.a l.pr 74.hf 2.v 1.2w"
            + " e8.2l b6.k 1 1.o f.7 4.3 2j.1 3 2i.1 43.f w.11 9 1c.1r v.28 1b 2g.4n 534.1r hkw.x 2u.2 4l.9 6s 4g a"
            + "z e.1 g5u.1 5s.9 m.y 1.i 1.3 43 1.v q.5 q.a a 19.1 1s.6 1.6 a.4 76.2 4.18 3.8 28.c 1f.18 6c.q 10o4.3"
            + " 318.6x 6.c3 4c.37 1o.6t a.12 2.1p 3.g 8.1 7.t 4.1o 5x.j c.j c.2e 9.o 3r.2c 1.1y 1.1 2 2.1 2.3 1.b 1"
            + " 1.6 1.1s 1.3 2.7 1.6 1.r 1.3 1.4 1 3.6 1.9f 2.83 2.1d 41d.1v 24.1o jm.17 4.2r c.e 2.e 1.e 1.10 a.4t"
            + " 1k.p 1.1 d.17 4.8 7.1 e.5 4a.rb 4.g 3.c 3.3a 4.2m 6.b 4 f.b 4.1j 8.9 6.13 8.t 2.b 4.1 1q.9f c.d 2.c"
            + " 3.9 5.1j 7.e 2.a 6.8 7.42 1.2t gvlz u.2n";
        case "sc:Coptic": return
            "rm.d 80g.37 5.6";
        case "sc:Cuneiform": return
            "1kw0.pl 2u.32 1.4 b.5f";
        case "sc:Cypriot": return
            "1g5c.5 2 1.17 1.1 3 2";
        case "sc:Cypro_Minoan": return
            "1nyo.2q";
        case "sc:Cyrillic": return
            "sg.3o 2.4o 4ls.a 4g 24 38n.v nr4.2n ham.1 18n4.1p x";
        case "sc:Deseret": return
            "1fcw.27";
        case "sc:Devanagari": return
            "1s0.28 4.e 2.p vhc.v mio.9";
        case "sc:Dives_Akuru": return
            "1ji8.6 2 2.7 1.1 1.t 1.1 2.b 9.9";
        case "sc:Dogra": return
            "1jb4.1n";
        case "sc:Duployan": return
            "2fpc.2y 5.c 3.8 7.9 2.3";
        case "sc:Egyptian_Hieroglyphs": return
            "1o1s.ut a.32y";
        case "sc:Elbasan": return
            "1fk0.13";
        case "sc:Elymaic": return
            "1hpc.m";
        case "sc:Ethiopic": return
            "3k0.20 1.3 2.6 1 1.3 2.14 1.3 2.w 1.3 2.6 1 1.3 2.e 1.1k 1.3 2.1u 2.v 3.p 546.m 9.6 1.6 1.6 1.6 1.6 "
            + "1.6 1.6 1.6 opu.5 2.5 2.5 9.6 1.6 1qk1.6 1.3 1.1 1.e";
        case "sc:Garay": return
            "1h6o.11 3.s 8.1";
        case "sc:Georgian": return
            "3a8.11 1 5 2.16 1.3 2a8.16 2.2 37k.11 1 5";
        case "sc:Glagolitic": return
            "8ow.2n 2e1s.6 1.g 2.6 1.1 1.4";
        case "sc:Gothic": return
            "1f74.q";
        case "sc:Grantha": return
            "1ibk.3 1.7 2.1 2.l 1.6 1.1 1.4 2.8 2.1 2.2 2 6 5.6 2.6 3.4";
        case "sc:Greek": return
            "og.3 1.2 2.3 1 4 1 1.2 1 1.j 1.1q e.f 4yu.4 1e.4 4.4 2c 8w.l 2.5 2.11 2.5 2.7 1 1 1 1.u 2.1g 1.e 1.d"
            + " 2.5 1.i 2.2 1.8 87 rb2 gyi.26 h 155r.1x";
        case "sc:Gujarati": return
            "22p.2 1.8 1.2 1.l 1.6 1.1 1.4 2.9 1.2 1.2 2 f.3 2.b 7.6";
        case "sc:Gunjala_Gondi": return
            "1kdc.5 1.1 1.10 1.1 1.5 7.9";
        case "sc:Gurmukhi": return
            "1z5.2 1.5 4.1 2.l 1.6 1.1 1.1 1.1 2 1.4 4.1 2.2 3 7.3 1 7.g";
        case "sc:Gurung_Khema": return
            "1xq8.1l";
        case "sc:Han": return
            "96o.p 1.2g c.5x 1b 1 p.8 e.3 qs.533 1s.g73 hkw.a5 2.2x n48.1 c.1 sge.wyn w.37d 6.65 2.4g1 e.5rk f.h9"
            + " 1wi.f1 15u.3t6 5.38f";
        case "sc:Hangul": return
            "3cw.73 5ym.1 75.2l 35.u 1t.u nhd.s hv.8mb c.m 4.1c 7tw.u 3.5 2.5 2.5 2.2";
        case "sc:Hanifi_Rohingya": return
            "1h4w.13 8.9";
        case "sc:Hanunoo": return
            "4kg.k";
        case "sc:Hatran": return
            "1gbk.i 1.1 5.4";
        case "sc:Hebrew": return
            "13l.1i 8.q 4.5 1cfc.p 1.4 1 1.1 1.1 1.9";
        case "sc:Hiragana": return
            "9j5.2d 6.2 23q9.7y i t.2 crx";
        case "sc:Imperial_Aramaic": return
            "1g74.l 1.8";
        case "sc:Inherited": return
            "lc.33 7p.1 ck.a q kg.3 3ff.u e9.2 1.c 1.6 4 6 3.1 5i.1r ek.1 5e.w 309.3 2z.1 14kl.f g.d r3 6a 38a 11"
            + "38.19 2.m f4.2 h.7 2.6 u.3 h45u.6n";
        case "sc:Inscriptional_Pahlavi": return
            "1gtc.i 5.7";
        case "sc:Inscriptional_Parthian": return
            "1gsg.l 2.7";
        case "sc:Javanese": return
            "xhc.25 2.9 4.1";
        case "sc:Kaithi": return
            "1hts.1u a";
        case "sc:Kannada": return
            "2gw.c 1.2 1.m 1.9 1.4 2.8 1.2 1.3 7.1 6.1 1.3 2.9 1.2";
        case "sc:Katakana": return
            "9lt.2h 2.2 6o.f 5s.1a 1.2f 14b2.9 1.18 ytu.3 1.6 1.1 1 7z.2 1e e.3";
        case "sc:Kawi": return
            "1kow.g 1.14 3.s";
        case "sc:Kayah_Li": return
            "xds.19 1";
        case "sc:Kharoshthi": return
            "1gjk.3 1.1 5.7 1.2 1.s 2.2 4.9 7.8";
        case "sc:Khitan_Small_Script": return
            "20o4 5cr.d1 15";
        case "sc:Khmer": return
            "4n4.2l 2.9 6.9 di.v";
        case "sc:Khojki": return
            "1i4g.h 1.1a";
        case "sc:Khudawadi": return
            "1i9c.1m 5.9";
        case "sc:Kirat_Rai": return
            "205c.1l";
        case "sc:Lao": return
            "2v5.1 1 1.4 1.n 1 1.m 2.4 1 1.6 1.9 2.3";
        case "sc:Latin": return
            "1t.p 6.p 1b f 5.m 1.u 1.cg 13.4 55n.11 6.1c 5.3 5.c 1.1x 1t.73 a9 d g.c 3x.1 6 r h.14 253.v o82.2t 3"
            + ".1u 2.1 1 1.7 l.d mo.16 1.8 1.3 fpy.6 t6.p 6.p 1lx.5 1.15 1.8 16it.u 6.5";
        case "sc:Lepcha": return
            "5j4.1j 3.e 3.2";
        case "sc:Limbu": return
            "4xs.u 1.b 4.b 4 3.b";
        case "sc:Linear_A": return
            "1fr4.8m 9.l a.7";
        case "sc:Linear_B": return
            "1ekg.b 1.p 1.i 1.1 1.e 2.d y.3e";
        case "sc:Lisu": return
            "wk0.1b o8g";
        case "sc:Lycian": return
            "1f28.s";
        case "sc:Lydian": return
            "1gdc.p 5";
        case "sc:Mahajani": return
            "1hzk.12";
        case "sc:Makasar": return
            "1ko0.o";
        case "sc:Malayalam": return
            "2kg.c 1.2 1.1e 1.2 1.5 4.f 2.p";
        case "sc:Mandaic": return
            "1mo.r 2";
        case "sc:Manichaean": return
            "1gow.12 4.b";
        case "sc:Marchen": return
            "1k6o.v 2.l 1.d";
        case "sc:Masaram_Gondi": return
            "1kao.6 1.1 1.17 3 1.1 1.8 8.9";
        case "sc:Medefaidrin": return
            "20cg.2i";
        case "sc:Meetei_Mayek": return
            "xr4.m 5l.19 2.9";
        case "sc:Mende_Kikakui": return
            "2oe8.5g 2.f";
        case "sc:Meroitic_Cursive": return
            "1ggw.n 4.j 2.19";
        case "sc:Meroitic_Hieroglyphs": return
            "1gg0.v";
        case "sc:Miao": return
            "20hs.22 4.1k 7.g";
        case "sc:Modi": return
            "1iww.1w b.9";
        case "sc:Mongolian": return
            "4qo.1 2 1.j 6.2g 7.16 1e45.c";
        case "sc:Mro": return
            "1zk0.u 1.9 4.1";
        case "sc:Multani": return
            "1i80.6 1 1.3 1.e 1.a";
        case "sc:Myanmar": return
            "35s.4f u9s.u 2p.v le8.j";
        case "sc:Nabataean": return
            "1g8w.u 8.8";
        case "sc:Nag_Mundari": return
            "2nrk.15";
        case "sc:Nandinagari": return
            "1jmo.7 2.19 2.a";
        case "sc:New_Tai_Lue": return
            "51c.17 4.p 6.a 3.1";
        case "sc:Newa": return
            "1iio.2j 1.4";
        case "sc:Nko": return
            "1j4.1m 2.2";
        case "sc:Nushu": return
            "20o1 cy6.az";
        case "sc:Nyiakeng_Puachue_Hmong": return
            "2n0g.18 3.d 2.9 4.1";
        case "sc:Ogham": return
            "4g0.s";
        case "sc:Ol_Chiki": return
            "5lc.1b";
        case "sc:Ol_Onal": return
            "2nyo.16 4";
        case "sc:Old_Hungarian": return
            "1h1c.1e d.1e 7.5";
        case "sc:Old_Italic": return
            "1f5s.z 9.2";
        case "sc:Old_North_Arabian": return
            "1gn4.v";
        case "sc:Old_Permic": return
            "1f80.16";
        case "sc:Old_Persian": return
            "1fa8.z 4.d";
        case "sc:Old_Sogdian": return
            "1hj4.13";
        case "sc:Old_South_Arabian": return
            "1gm8.v";
        case "sc:Old_Turkic": return
            "1gxs.20";
        case "sc:Old_Uyghur": return
            "1hm8.p";
        case "sc:Oriya": return
            "269.2 1.7 2.1 2.l 1.6 1.1 1.4 2.8 2.1 2.2 7.2 4.1 1.4 2.h";
        case "sc:Osage": return
            "1fhs.z 4.z";
        case "sc:Osmanya": return
            "1fgg.t 2.9";
        case "sc:Pahawh_Hmong": return
            "1zpc.1x a.9 1.6 1.k 5.i";
        case "sc:Palmyrene": return
            "1g80.v";
        case "sc:Pau_Cin_Hau": return
            "1juo.1k";
        case "sc:Phags_Pa": return
            "x8g.1j";
        case "sc:Phoenician": return
            "1gcg.r 3";
        case "sc:Psalter_Pahlavi": return
            "1gu8.h 7.3 c.6";
        case "sc:Rejang": return
            "xf4.z b";
        case "sc:Runic": return
            "4gw.22 3.a";
        case "sc:Samaritan": return
            "1kw.19 2.e";
        case "sc:Saurashtra": return
            "xa8.1x 8.b";
        case "sc:Sharada": return
            "1i0w.2n";
        case "sc:Shavian": return
            "1ff4.1b";
        case "sc:Siddham": return
            "1itc.1h 2.11";
        case "sc:SignWriting": return
            "2l8g.i3 f.4 1.e";
        case "sc:Sinhala": return
            "2o1.2 1.h 3.n 1.8 1 2.6 3 4.5 1 1.7 6.9 2.2 1fcc.j";
        case "sc:Sogdian": return
            "1hkg.15";
        case "sc:Sora_Sompeng": return
            "1hw0.o 7.9";
        case "sc:Soyombo": return
            "1jrk.2a";
        case "sc:Sundanese": return
            "5fk.1r 74.7";
        case "sc:Sunuwar": return
            "1k1s.x e.9";
        case "sc:Syloti_Nagri": return
            "x6o.18";
        case "sc:Syriac": return
            "1ds.d 1.1n 2.2 7k.a";
        case "sc:Tagalog": return
            "4jk.l 9";
        case "sc:Tagbanwa": return
            "4m8.c 1.2 1.1";
        case "sc:Tai_Le": return
            "500.t 2.4";
        case "sc:Tai_Tham": return
            "55s.1q 1.s 2.a 6.9 6.d";
        case "sc:Tai_Viet": return
            "xog.1u o.4";
        case "sc:Takri": return
            "1j0g.1l 6.9";
        case "sc:Tamil": return
            "29u.1 1.5 3.2 1.3 3.1 1 1.1 3.1 3.2 3.b 4.4 3.2 1.3 2 6 e.k 1ih1.1d d";
        case "sc:Tangsa": return
            "1zlc.26 1.9";
        case "sc:Tangut": return
            "20o0 v.4qf 8.lb e8.8";
        case "sc:Telugu": return
            "2dc.c 1.2 1.m 1.f 2.8 1.2 1.3 7.1 1.2 2 2.3 2.9 7.8";
        case "sc:Thaana": return
            "1hc.1d";
        case "sc:Thai": return
            "2rl.1l 5.r";
        case "sc:Tibetan": return
            "2yo.1z 1.z 4.12 1.z 1.e 1.6 4.1";
        case "sc:Tifinagh": return
            "8xc.1j 7.1 e";
        case "sc:Tirhuta": return
            "1im8.1z 8.9";
        case "sc:Todhri": return
            "1fpc.1f";
        case "sc:Toto": return
            "2nbk.u";
        case "sc:Tulu_Tigalari": return
            "1if4.9 1 2 1.11 1.9 1 2 1.3 1.9 1.1 8.1";
        case "sc:Ugaritic": return
            "1f9c.t 1";
        case "sc:Vai": return
            "wlc.8b";
        case "sc:Vithkuqi": return
            "1fn4.a 1.e 1.6 1.1 1.a 1.e 1.6 1.1";
        case "sc:Wancho": return
            "2ncw.1l 5";
        case "sc:Warang_Citi": return
            "1jfk.2a c";
        case "sc:Yezidi": return
            "1hfk.15 1.2 2.1";
        case "sc:Yi": return
            "vls.wc 3.1i";
        case "sc:Zanabazar_Square": return
            "1jpc.1z";
        default: return null;
        }
    }

    private static String scxSet(String name) {
        switch (name) {
        case "scx:Adlam": return
            "17j w 55a 2r5 2fge.23 4.9 4.1";
        case "scx:Ahom": return
            "1j40.q 2.e 4.m";
        case "scx:Anatolian_Hieroglyphs": return
            "1s00.g6";
        case "scx:Arabic": return
            "16o.4 1.5y 1.x 28.1b 6o.u 1.1 5.22 1.s 4lr 2r5 14i6.36 g.cc 2.1h 7 w.f 34.4 1.3q rn.r 290.u 1v.2 1j."
            + "3 181s.3 1.q 1.1 1 2 1.9 1.3 1 1 6 4 1 1 1.2 1.1 1 2 1 1 1 1 1.1 1 2.3 1.6 1.3 1.3 1 1.9 1.g 5.2 1.4"
            + " 1.g 1g.1";
        case "scx:Armenian": return
            "lk fc.11 2.1d 2.2 1chv.4";
        case "scx:Avestan": return
            "53 8zc.1 17m6.1h 3.6";
        case "scx:Balinese": return
            "5c0.24 1.1d";
        case "scx:Bamum": return
            "www.2f 124o.fs";
        case "scx:Bassa_Vah": return
            "1zo0.t 2.5";
        case "scx:Batak": return
            "5hc.1f 8.3";
        case "scx:Bengali": return
            "jg 1as.1 h.1 q.3 1.7 2.1 2.l 1.6 1 3.3 2.8 2.1 2.3 8 4.1 1.4 2.o 3pt 1 2.1 1 8 8 2 4 2.2 rnd";
        case "scx:Bhaiksuki": return
            "1k3k.8 1.18 1.d a.s";
        case "scx:Bopomofo": return
            "jr 1.2 d g.1 8wl.2 4.9 1.c a.3 2 6 5f 9.16 34.v 14ed.1 7u.4";
        case "scx:Brahmi": return
            "1hq8.25 4.z 9";
        case "scx:Braille": return
            "7wg.73";
        case "scx:Buginese": return
            "54w.r 2.1 sdr";
        case "scx:Buhid": return
            "4l1.1 9.j";
        case "scx:Canadian_Aboriginal": return
            "3y8.hr fk.1x 1ewq.f";
        case "scx:Carian": return
            "53 68y 2 2qb 15ym.1c";
        case "scx:Caucasian_Albanian": return
            "lg 18 18 1exd.1f b";
        case "scx:Chakma": return
            "1ye.9 18w.9 1epi.1g 1.h";
        case "scx:Cham": return
            "xkw.1i 9.d 2.9 2.3";
        case "scx:Cherokee": return
            "lc.2 1 6.1 m.1 b.1 38u.2d 2.5 twy.27";
        case "scx:Chorasmian": return
            "1ho0.r";
        case "scx:Common": return
            "0.1s q.5 q.1a 1.b 1.1 1.4 n v ch.2 1.9 1 3 1.8 1 1.5 5.4 2.j 3i 6 1 hp 5z ec 124 b9.3 36v.b 2.w 1.u "
            + "1.9 1.1 1.6 1.a 3.a 1.e h.w 1r.11 1.2 2.5 1.q 1.g 15.2 4.ih m.a l.pr 74.hf 2.v 1.2w e8.m 1.n 2.9 1.3"
            + " 1 1.p bm 3 d d l ep.n v 1d.e c.3 4h.9 5.2n v 534.1r hl4.p 2u.2 r4 e.1 gbo.9 m.k 2.b 1.i 1.3 43 1.v "
            + "q.5 q.5 3j.6 1.6 a.4 b6.c 1f.18 13wj.6x 6.c3 4c.37 1o.6t a.12 2.1p 3.g 8.1 7.t 4.1o 5x.j c.j c.2e r."
            + "6 3r.2c 1.1y 1.1 2 2.1 2.3 1.b 1 1.6 1.1s 1.3 2.7 1.6 1.r 1.3 1.4 1 3.6 1.9f 2.83 2.1d 41d.1v 24.1o "
            + "jm.17 4.2r c.e 2.e 1.e 1.10 a.4t 1k.p 1.1 d.17 4.8 n.5 4a.rb 4.g 3.c 3.3a 4.2m 6.b 4 f.b 4.1j 8.9 6."
            + "13 8.t 2.b 4.1 1q.9f c.d 2.c 3.9 5.1j 7.e 2.a 6.8 7.42 1.2t gvlz u.2n";
        case "scx:Coptic": return
            "53 g8 3.1 1 30.1 30.d 80g.37 5.6 7r 1614.r";
        case "scx:Cuneiform": return
            "1kw0.pl 2u.32 1.4 b.5f";
        case "scx:Cypriot": return
            "1erk.2 4.18 3.8 1c0.5 2 1.17 1.1 3 2";
        case "scx:Cypro_Minoan": return
            "1erk.1 972.2q";
        case "scx:Cyrillic": return
            "jg 1v.2 1 1 1 2 5 6m.8f 4ls.a 4g 24 3j 353.v 1v np8.2n ham.1 18n4.1p x";
        case "scx:Deseret": return
            "1fcw.27";
        case "scx:Devanagari": return
            "jg 18j.2a 2.16 3tc.12 1.1 s6 qpr.9 4m.v mio.9";
        case "scx:Dives_Akuru": return
            "1ji8.6 2 2.7 1.1 1.t 1.1 2.b 9.9";
        case "scx:Dogra": return
            "1us.b vcw.9 m2u.1n";
        case "scx:Duployan": return
            "53 gf.1 1 o.1 8if 26kj.2y 5.c 3.8 7.9 2.7";
        case "scx:Egyptian_Hieroglyphs": return
            "1o1s.ut a.32y";
        case "scx:Elbasan": return
            "53 gd 1eyi.13";
        case "scx:Elymaic": return
            "1hpc.m";
        case "scx:Ethiopic": return
            "lq 2y9.20 1.3 2.6 1 1.3 2.14 1.3 2.w 1.3 2.6 1 1.3 2.e 1.1k 1.3 2.1u 2.v 3.p 546.m 9.6 1.6 1.6 1.6 1"
            + ".6 1.6 1.6 1.6 opu.5 2.5 2.5 9.6 1.6 1qk1.6 1.3 1.1 1.e";
        case "scx:Garay": return
            "170 e 3 1fz4.11 3.s 8.1";
        case "scx:Georgian": return
            "53 y9 26u.11 1 5 2.1b 2a8.16 2.2 pm 2hx.11 1 5 77";
        case "scx:Glagolitic": return
            "53 gb 1 am 2 75 29d 31a 2at.2n df nqj 1pxs.6 1.g 2.6 1.1 1.4";
        case "scx:Gothic": return
            "53 gc.1 2 14 1eke.q";
        case "scx:Grantha": return
            "1u9.1 h.1 hs.d 3bw 1.1 u.2 3.1 s6 1btb.3 1.7 2.1 2.l 1.6 1.1 1.4 1.9 2.1 2.2 2 6 5.6 2.6 3.4 2fv.1 1";
        case "scx:Greek": return
            "53 g8.1 2 1 1 a 1a 2 16.7 2.3 1 4 1 1.2 1 1.j 1.1q e.f 4yu.4 1e.4 4.4 2c.2 8u.l 2.5 2.11 2.5 2.7 1 1"
            + " 1 1.u 2.1g 1.e 1.d 2.5 1.i 2.2 1.8 2m 5k rb2 gyi.26 h 155r.1x";
        case "scx:Gujarati": return
            "1u9.1 h.1 7v.2 1.8 1.2 1.l 1.6 1.1 1.4 2.9 1.2 1.2 2 f.3 2.b 7.6 v1s.9";
        case "scx:Gunjala_Gondi": return
            "53 1po.1 1iii.5 1.1 1.10 1.1 1.5 7.9";
        case "scx:Gurmukhi": return
            "1u9.1 h.1 4b.2 1.5 4.1 2.l 1.6 1.1 1.1 1.1 2 1.4 4.1 2.2 3 7.3 1 7.g v5l.9";
        case "scx:Gurung_Khema": return
            "1ut 1vve.1l";
        case "scx:Han": return
            "53 91k.p 1.2g c.5x q.f 1.2 1.c 1.c 1.c 2 6.8 57 44.f w.11 9 1c.13 1k.1c f.b 1f 2g.o a.4 2o.u 1.533 1"
            + "s.g73 1ds.7 g6w.a5 2.2x ob.1 7u.4 m7w.1 c.1 jn2.h 63i.1 2pa.wyn w.37d 6.65 2.4g1 e.5rk f.h9 1wi.f1 1"
            + "5u.3t6 5.38f";
        case "scx:Hangul": return
            "3cw.73 5xd.2 4.9 1.c e.2 6 5f 1h.2l 35.u 1t.u nhd.s hv.8mb c.m 4.1c 7k9.1 7u.4 1m.u 3.5 2.5 2.5 2.2";
        case "scx:Hanifi_Rohingya": return
            "170 e 3 w 43 1fsb.13 8.9";
        case "scx:Hanunoo": return
            "4kg.m";
        case "scx:Hatran": return
            "1gbk.i 1.1 5.4";
        case "scx:Hebrew": return
            "lj.1 i0.1i 8.q 4.5 1cfc.p 1.4 1 1.1 1.1 1.9";
        case "scx:Hiragana": return
            "9hd.2 4.9 1.c g.5 1 4.1 3.2d 2.7 2i.1 14js.1 7u.4 a 19.1 yu9.7y i t.2 crx";
        case "scx:Imperial_Aramaic": return
            "1g74.l 1.8";
        case "scx:Inherited": return
            "lr 2 1.b 1.1 3.6 2 2.f 1.1 1.h 1.4 1.3 168.1 3ff.u kz.1h 1 1.4 ek.1 5e.v 17o0.f g.d r3 14hu.19 2.m f"
            + "4.2 h.7 2.6 u.3 h45u.6n";
        case "scx:Inscriptional_Pahlavi": return
            "1gtc.i 5.7";
        case "scx:Inscriptional_Parthian": return
            "1gsg.l 2.7";
        case "scx:Javanese": return
            "xhc.25 1.a 4.1";
        case "scx:Kaithi": return
            "1uu.9 79d o3i.9 kli.1u a";
        case "scx:Kannada": return
            "1u9.1 h.1 m2.c 1.2 1.m 1.9 1.4 2.8 1.2 1.3 7.1 6.1 1.3 2.9 1.2 34s 1.1 6 n 1 ri3.5";
        case "scx:Katakana": return
            "lh t 8v1.2 4.9 1.c g.5 1 4.1 2j.3 3.2n 6o.f 5s.1a 1.2f 1431.1 7u.1q yts.3 1.6 1.1 1 7z.2 1e e.3";
        case "scx:Kawi": return
            "1kow.g 1.14 3.s";
        case "scx:Kayah_Li": return
            "xds.1b";
        case "scx:Kharoshthi": return
            "1gjk.3 1.1 5.7 1.2 1.s 2.2 4.9 7.8";
        case "scx:Khitan_Small_Script": return
            "20o4 5cr.d1 15";
        case "scx:Khmer": return
            "4n4.2l 2.9 6.9 di.v";
        case "scx:Khojki": return
            "25i.9 v28.9 kw6.h 1.1a";
        case "scx:Khudawadi": return
            "1us.1 vd6.9 l12.1m 5.9";
        case "scx:Kirat_Rai": return
            "205c.1l";
        case "scx:Lao": return
            "2v5.1 1 1.4 1.n 1 1.m 2.4 1 1.6 1.9 2.3";
        case "scx:Latin": return
            "1t.p 6.p 1b c 2 5.m 1.u 1.cg 3 a 1.2 1 9 1 6.4 r.e 1.1 1 c 2.2 7.1 1.1 12 5 4.c 7p.1 y2.1 1ig 2dg.11"
            + " 6.1c 5.3 5.c 1.1x 1l 7.73 8f 1t d g.c 2b 1l.1 6 r h.14 253.v bb nvs.7 q.2t 3.1u 2.1 1 1.7 l.d 8e e9"
            + ".16 1.8 1.3 fpy.6 t6.p 6.p 1lx.5 1.15 1.8 16it.u 6.5";
        case "scx:Lepcha": return
            "5j4.1j 3.e 3.2";
        case "scx:Limbu": return
            "1ut 32y.u 1.b 4.b 4 3.b";
        case "scx:Linear_A": return
            "1err.18 y4.8m 9.l a.7";
        case "scx:Linear_B": return
            "1ekg.b 1.p 1.i 1.1 1.e 2.d y.3e 5.2 4.18 3.8";
        case "scx:Lisu": return
            "jg g 8xo.1 n2c.1b o8g";
        case "scx:Lycian": return
            "6e2 18o5.s";
        case "scx:Lydian": return
            "53 8zd 178u.p 5";
        case "scx:Mahajani": return
            "53 1po.b vcw.9 kra.12";
        case "scx:Makasar": return
            "1ko0.o";
        case "scx:Malayalam": return
            "1u9.1 h.1 pm.c 1.2 1.1e 1.2 1.5 4.f 2.p 316 n ri5.2";
        case "scx:Mandaic": return
            "18g e7.r 2";
        case "scx:Manichaean": return
            "18g 1fgf.12 4.b";
        case "scx:Marchen": return
            "1k6o.v 2.l 1.d";
        case "scx:Masaram_Gondi": return
            "1us.1 1ifu.6 1.1 1.17 3 1.1 1.8 8.9";
        case "scx:Medefaidrin": return
            "20cg.2i";
        case "scx:Meetei_Mayek": return
            "xr4.m 5l.19 2.9";
        case "scx:Mende_Kikakui": return
            "2oe8.5g 2.f";
        case "scx:Meroitic_Cursive": return
            "1ggw.n 4.j 2.19";
        case "scx:Meroitic_Hieroglyphs": return
            "6e5 1a1u.v";
        case "scx:Miao": return
            "20hs.22 4.1k 7.g";
        case "scx:Modi": return
            "x80.9 lom.1w b.9";
        case "scx:Mongolian": return
            "4qo.p 6.2g 7.16 1hg 34h.1 5.3 19hw.c";
        case "scx:Mro": return
            "1zk0.u 1.9 4.1";
        case "scx:Multani": return
            "21y.9 1g5s.6 1 1.3 1.e 1.a";
        case "scx:Myanmar": return
            "35s.4f u4u 4x.u 2p.v le8.j";
        case "scx:Nabataean": return
            "1g8w.u 8.8";
        case "scx:Nag_Mundari": return
            "2nrk.15";
        case "scx:Nandinagari": return
            "1us.1 ow.9 35l 8 7 rhx.5 mei.7 2.19 2.a";
        case "scx:New_Tai_Lue": return
            "51c.17 4.p 6.a 3.1";
        case "scx:Newa": return
            "1iio.2j 1.4";
        case "scx:Nko": return
            "170 e 3 bk.1m 2.2 1cfy.1";
        case "scx:Nushu": return
            "20o1 cy6.az";
        case "scx:Nyiakeng_Puachue_Hmong": return
            "2n0g.18 3.d 2.9 4.1";
        case "scx:Ogham": return
            "4g0.s";
        case "scx:Ol_Chiki": return
            "5lc.1b";
        case "scx:Ol_Onal": return
            "1us.1 2m3u.16 4";
        case "scx:Old_Hungarian": return
            "6e2 2 2qb f 17we.1e d.1e 7.5";
        case "scx:Old_Italic": return
            "1f5s.z 9.2";
        case "scx:Old_North_Arabian": return
            "1gn4.v";
        case "scx:Old_Permic": return
            "53 g8 5.2 a a7 1ebw.16";
        case "scx:Old_Persian": return
            "1fa8.z 4.d";
        case "scx:Old_Sogdian": return
            "1hj4.13";
        case "scx:Old_South_Arabian": return
            "1gm8.v";
        case "scx:Old_Turkic": return
            "6e2 2qd 17tb.20";
        case "scx:Old_Uyghur": return
            "18g 1fht vx.p";
        case "scx:Oriya": return
            "1u9.1 h.1 bf.2 1.7 2.1 2.l 1.6 1.1 1.4 2.8 2.1 2.2 7.2 4.1 1.4 2.h 3fm n";
        case "scx:Osage": return
            "ld 2 6 24 1etz.z 4.z";
        case "scx:Osmanya": return
            "1fgg.t 2.9";
        case "scx:Pahawh_Hmong": return
            "1zpc.1x a.9 1.6 1.k 5.i";
        case "scx:Palmyrene": return
            "1g80.v";
        case "scx:Pau_Cin_Hau": return
            "1juo.1k";
        case "scx:Phags_Pa": return
            "4qq.1 1 1m1 34i nr1.1j";
        case "scx:Phoenician": return
            "1gcg.r 3";
        case "scx:Psalter_Pahlavi": return
            "18g 1flr.h 7.3 c.6";
        case "scx:Rejang": return
            "xf4.z b";
        case "scx:Runic": return
            "4gw.2g";
        case "scx:Samaritan": return
            "1kw.19 2.e 7hu";
        case "scx:Saurashtra": return
            "xa8.1x 8.b";
        case "scx:Sharada": return
            "1u9 3ut 1 2.1 2 rin.5 2 ksn.2n";
        case "scx:Shavian": return
            "53 1fa0.1b";
        case "scx:Siddham": return
            "1itc.1h 2.11";
        case "scx:SignWriting": return
            "2l8g.i3 f.4 1.e";
        case "scx:Sinhala": return
            "1us.1 t7.2 1.h 3.n 1.8 1 2.6 3 4.5 1 1.7 6.9 2.2 2yl 1cdq.j";
        case "scx:Sogdian": return
            "18g 1gbz.15";
        case "scx:Sora_Sompeng": return
            "1hw0.o 7.9";
        case "scx:Soyombo": return
            "1jrk.2a";
        case "scx:Sundanese": return
            "5fk.1r 74.7";
        case "scx:Sunuwar": return
            "lc.1 1 9 2 s 3 1jf2.x e.9";
        case "scx:Syloti_Nagri": return
            "1us.1 3k.9 v80.18";
        case "scx:Syriac": return
            "lf.1 2.1 1 l 2.2 7.1 1 kb e.1 2 w a.a q 3z.d 1.1n 2.2 7k.a 499 1";
        case "scx:Tagalog": return
            "4jk.l 9 l.1";
        case "scx:Tagbanwa": return
            "4l1.1 15.c 1.2 1.1";
        case "scx:Tai_Le": return
            "lc.1 5.1 3 2lv.9 1s6.t 2.4";
        case "scx:Tai_Tham": return
            "55s.1q 1.s 2.a 6.9 6.d";
        case "scx:Tai_Viet": return
            "xog.1u o.4";
        case "scx:Takri": return
            "1us.1 vd6.9 ls6.1l 6.9";
        case "scx:Tamil": return
            "1u9.1 h.1 f0.1 1.5 3.2 1.3 3.1 1 1.1 3.1 3.2 3.b 4.4 3.2 1.3 2 6 e.k 3bz ro8 ky5 1 1j.1 2gz.1d d";
        case "scx:Tangsa": return
            "1zlc.26 1.9";
        case "scx:Tangut": return
            "9gw.f dr 1qsw v.4qf 8.lb e8.8";
        case "scx:Telugu": return
            "1u9.1 h.1 ii.c 1.2 1.m 1.f 2.8 1.2 1.3 7.1 1.2 2 2.3 2.9 7.8 38a n";
        case "scx:Thaana": return
            "170 e.1 2 1s.9 7q.1d 1cn4 a";
        case "scx:Thai": return
            "jg q 17 19 24v.1l 5.r";
        case "scx:Tibetan": return
            "2yo.1z 1.z 4.12 1.z 1.e 1.6 4.1 6ct.3";
        case "scx:Tifinagh": return
            "le 1 2 1 8bq.1j 7.1 e";
        case "scx:Tirhuta": return
            "1u9.1 h.1 3v0 ri5.9 ldy.1z 8.9";
        case "scx:Todhri": return
            "ld 2 2 9 1 22 1f1d.1f";
        case "scx:Toto": return
            "jg 2ms3.u";
        case "scx:Tulu_Tigalari": return
            "2jq.9 35u 1 ri3.5 57 l1q.9 1 2 1.11 1.9 1 2 1.3 1.9 1.1 8.1";
        case "scx:Ugaritic": return
            "1f9c.t 1";
        case "scx:Vai": return
            "wlc.8b";
        case "scx:Vithkuqi": return
            "1fn4.a 1.e 1.6 1.1 1.a 1.e 1.6 1.1";
        case "scx:Wancho": return
            "2ncw.1l 5";
        case "scx:Warang_Citi": return
            "1jfk.2a c";
        case "scx:Yezidi": return
            "170 e 3 1s.9 1g5y.15 1.2 2.1";
        case "scx:Yi": return
            "9hd.1 5.9 2.7 67 lxg.wc 3.1i hwa.4";
        case "scx:Zanabazar_Square": return
            "1jpc.1z";
        default: return null;
        }
    }

    private static String boolSet(String name) {
        switch (name) {
        case "bool:ASCII_Hex_Digit": return
            "1c.9 7.5 q.5";
        case "bool:Alphabetic": return
            "1t.p 6.p 1b a 4 5.m 1.u 1.cp 4.b e.4 7 1 2e t.h 1.1 2.3 1 6 1.2 1 1.j 1.2a 1.3u 8.4l 1.11 2 6.14 13."
            + "d 1 1.1 1.1 1 8.q 4.3 t.a 5.1j 1.6 e.2t 1.7 4.7 4.2 a.2 2 g.1b d.2s o.w 9.1 4 5.n 2.i j.o 7.a 5.n 1."
            + "5 8 8.15 a.b 3.6 6.23 1.f 1.2 4.e d.i 1.7 2.1 2.l 1.6 1 3.3 3.7 2.1 2.1 1 8 4.1 1.4 c.1 a 4.2 1.5 4."
            + "1 2.l 1.6 1.1 1.1 1.1 4.4 4.1 2.1 4 7.3 1 h.5 b.2 1.8 1.2 1.l 1.6 1.1 1.4 3.8 1.2 1.1 3 f.3 l.3 4.2 "
            + "1.7 2.1 2.l 1.6 1.1 1.4 3.7 2.1 2.1 9.1 4.1 1.4 d g.1 1.5 3.2 1.3 3.1 1 1.1 3.1 3.2 3.b 4.4 3.2 1.2 "
            + "3 6 14.c 1.2 1.m 1.f 3.7 1.2 1.2 8.1 1.2 2 2.3 s.3 1.7 1.2 1.m 1.9 1.4 3.7 1.2 1.2 8.1 6.1 1.3 d.2 c"
            + ".c 1.2 1.14 2.7 1.2 1.2 1 5.3 7.4 m.5 1.2 1.h 3.n 1.8 1 2.6 8.5 1 1.7 i.1 d.1l 5.6 6 1f.1 1 1.4 1.n "
            + "1 1.i 1.2 2.4 1 6 e.3 w 1r.7 1.z 4.i 4.f 1.z 1v.1i 1 2.4 g.1r a.3 2.11 1 5 2.16 1.98 1.3 2.6 1 1.3 2"
            + ".14 1.3 2.w 1.3 2.6 1 1.3 2.e 1.1k 1.3 2.1u 11.f g.2d 2.5 3.h7 2.g 1.p 5.22 3.a 7.j b.k c.j c.c 1.2 "
            + "1.1 c.1f 2.i e 4 1v.2g 7.16 5.1x a.u 1.b 4.8 n.t 2.4 b.17 4.p 1i.r 4.1q 2.j 1e n.1 b.2 1d.1f 1.e 1.7"
            + " 1f.15 2.3 a.17 1.a e.1i m.2 a.z 2.a 5.16 2.2 15.3 1.5 1.1 3 5.5b j.x b.7p 2.5 2.11 2.5 2.7 1 1 1 1."
            + "u 2.1g 1.6 1 3.2 1.6 3.3 2.5 4.c 5.2 1.6 38 d g.c 2t 4 2.9 1 3.4 6 1 1 1.3 1.a 2.3 5.4 4 h.14 ml.1f "
            + "1ee.6c 6.3 3.1 c.11 1 5 2.1j 7 g.m 9.6 1.6 1.6 1.6 1.6 1.6 1.6 1.6 1.v 1b d1.2 p.8 7.4 2.4 4.2d 6.2 "
            + "1.2h 1.3 5.16 1.2l h.v 1c.f e8.533 1s.h3g 1v.19 2.7g 3.f a.1 k.1a 5.7 3.34 13.8 2.2u 2.1u 2.1 1 1.7 "
            + "l.j 1.w o.1f c.1v 1 18.5 3 1.2 a.w 5.y d.s 3.1e 1.b f g.f a.4 1.1i 9.d i.m 3.1w 1 1 o.2 2.f 2.3 b.5 "
            + "2.5 2.5 9.6 1.6 1.16 1.d 6.3e l.8mb c.m 4.1c 6is.a5 2.2x 12.6 c.4 5.b 1.c 1.4 1 1.1 1.1 1.2z x.a2 i."
            + "1r 2.1h 14.b 38.4 1.3q 10.p 6.p b.2g 3.5 2.5 2.5 2.2 z.b 1.p 1.i 1.1 1.e 2.d y.3e 1x.1g 7f.s 3.1c 1b"
            + ".v d.t 5.16 5.t 2.z 4.7 1.4 16.4d i.z 4.z 4.13 8.1f c.a 1.e 1.6 1.1 1.a 1.e 1.6 1.1 3.1f c.8m 9.l a."
            + "7 o.5 1.15 1.8 1x.5 2 1.17 1.1 3 2.m a.m 9.u 1t.i 1.1 a.l a.p 1y.1j 6.1 1s.3 1.1 5.7 1.2 1.s 16.s 3."
            + "s z.7 1.r r.1h a.l a.i d.h 32.20 1j.1e d.1e d.13 y.r 3 5.m 6y.15 1.1 3.1 g.2 1j 3.s a 8.l 16.h 1a.k "
            + "r.m 9.1x 17.4 a.1k 9 d.o n.1e h.3 8.y 3 9.1r 1.3 9.1 a 1 z.h 1.x 2 6.3 1q.6 1 1.3 1.e 1.9 7.1k n.3 1"
            + ".7 2.1 2.l 1.6 1.1 1.4 3.7 2.1 2.1 3 6 5.6 s.9 1 2 1.11 1.9 1 2 1.3 1.1 3 1 18.1t 1.2 1.3 k.2 u.1t 2"
            + ".1 1 54.1h 2.6 p.5 y.1q 1 3 1n.1h 2 1z.q 2.d l.6 55.1k 2v.1r v.7 2 2.7 1.1 1.t 1.1 2.1 2.3 2l.7 2.19"
            + " 2.5 1 1.1 r.1e 2.9 h.1z 5 i.20 5j.w v.8 1.18 1.6 1 1d.t 2.l 1.d 21.6 1.1 1.17 3 1.1 1.2 1 2.1 o.5 1"
            + ".1 1.10 1.1 1.3 1 93.m 9.g 1.14 3.2 33 27.pl 2u.32 h.5f 218.2o f.tr h.5 p.32y 5.g6 5a1.1a 1ch.fs 7.u"
            + " h.26 h.t i.1b g.3 v.k 5.i c0.18 5v.1r 3k.22 4.1k 7.g 1s.1 1 c.1 e.4qf 8.yd 15.9 6w7.3 1.6 1.1 1.82 "
            + "f t.2 2 e.3 8.az 1s4.2y 5.c 3.8 7.9 4 4m9.2c 1.1y 1.1 2 2.1 2.3 1.b 1 1.6 1.1s 1.3 2.7 1.6 1.r 1.3 1"
            + ".4 1 3.6 1.9f 2.o 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.7 1f8.u 6.5 5x.6 1.g 2.6 1.1 1.4 5.1p x 34.1"
            + "8 a.6 g 8x.t i.17 dg.r 6c.t 2 dr.6 1.3 1.1 1.e 1.5g 1n.1v 3 3 xg.3 1.q 1.1 1 2 1.9 1.3 1 1 6 4 1 1 1"
            + ".2 1.1 1 2 1 1 1 1 1.1 1 2.3 1.6 1.3 1.3 1 1.9 1.g 5.2 1.4 1.g hg.p 6.p 6.p 2uu.wyn w.37d 6.65 2.4g1"
            + " e.5rk f.h9 1wi.f1 15u.3t6 5.38f";
        case "bool:Bidi_Control": return
            "17g 54h.1 q.4 1j.3";
        case "bool:Bidi_Mirrored": return
            "14.1 i 1 s 1 t 1 19 f 2v2.3 1gd.1 1wc.1 a.1 1i.1 e.1 4x 5c.3 3.5 3 3.1 3.3 1.3 1 1 4.8 5 1.h 5.3 9.1"
            + " 1 1.7 1.v 2.3 5 9.1 2.i 5.1 9.4 2.1 4.n 2.f 8.3 k.1 7.1 u5.d 22 2.3 1.1 1.2 5.3 5.2 3.d b7.l 2.5 1."
            + "d 8 7.5 3 4.4 1.1 2.4 4 1.2 2.1 a.5 2.1 c.i 1.3 2 1 2 1.3 5.1 6.2 o.1 b.1 4.3 1.1 2.1 4.16 2.7 1.13 "
            + "5 1 3.4 5.2 4 3.4 1 74 eb.3 3.1 1.1 e.1 2.9 17.7 bv.9 2.7 14ql.5 5.1 4i.1 i 1 s 1 t 1 1.1 1.1 16k7 1"
            + "l 1l 1l 1l";
        case "bool:Case_Ignorable": return
            "13 6 b z 1 1z 4 1 4 2.1 dz.5b 4.1 4 9.1 1 6z.6 5r 5 1d.18 1 1.1 1.1 1 18 b.5 a.a 1 z a.k g 2t.7 1.9 "
            + "1.3 x 1 u.q 2j.a 1m.a 4 2 o.n 17.2 18 7.1 5.8 15.1l 1j 1 4.7 4 3.6 a.1 d f 1m 4.3 8 k.1 q 2.1 1l 4.1"
            + " 4.1 2.2 3 u.1 3 b.1 1l 4.4 1.1 4 k.1 m.5 1 1m 2 1.3 8 7.1 b.1 u 1p c 1e 3 1j 1.2 5.2 1.3 7.1 b.1 t "
            + "1m 2 6 5.1 k.1 s.1 1l.1 4.3 8 k.1 t 20 7.2 1 2i 2.6 b.8 2q 2.8 9 1.6 21.1 r 1 1 1j.d 1.4 1.1 5.a 1.z"
            + " 9 2u.3 1.5 1.1 2.1 p.1 4.2 g.3 d 2.1 6 f 2m gw.2 qa.2 t.1 u.1 u.1 1s.1 1.6 8 2.a 3 5 19.4 1f 1t.1 y"
            + " 3a.2 4.1 9 6.2 63.1 2 1m 1.6 1 1 2.7 6.9 2 13 8.u 1d.3 1c 1.4 1 5 14.8 c.1 w.3 2.1 1.2 1k 1.1 3 1.2"
            + " 1m.7 2.1 1s.5 2a.2 1.c 1.6 4 6 3.1 1e.1q d y.2s cd 1.2 b.2 d.2 d.2 d.1 c.4 8.1 a 2 2.4 1d.4 1.9 1 d"
            + " g.c 1f.w 2a3.1 35.2 3h f 2o.v 1b d1 10.3 3.4 5 2l.5 2l.2 lxy yq.5 7i 2q.3 1.9 1 s.3 28.1 e.x 26 n.2"
            + " 2v.2 3.1 8 3 4 p.1 5 47.1 q.h d 12.7 p.a 1a.2 1c 2.3 2.1 h l.1 1u.5 2.1 2.1 c 8 z b 1f 1.2 2.1 5.1 "
            + "1 r e.1 5.1 1 2s.4 9.2 3d 2 4 fn4 43.g fx.f 3 c.f y 2 4p 7 6 b z 1 1b 19.1 1v l.2 e9 6a 45.4 sl.5 1."
            + "15 1.8 g6.2 1.1 5.3 14.2 4 4l.1 fx.3 12 q.4 1 8r.1 27.3 1y.a 1d.3 3f 1i.e 15 2.1 a.2 1d.3 2.1 2 4 a "
            + "1e.2 10.4 1.7 1q c.1 1g.8 a.3 2 2n.2 2 1.1 6 2 4d 3.7 l.1 1l.1 3 11.6 3.4 1y.5 d 1 1 e.1 2d.7 2.2 1 "
            + "n 2c.5 1 4.1 1.1 6m.3 6.1 1.1 r.1 2d.7 2 1.1 2y 1 2.5 1 2t 1 2.3 1.4 77.8 1.1 74.1 1 4 40.3 2.1 4 w."
            + "9 14.5 2.3 8 9.5 2.2 1a.c 1.1 ba.6 1.5 1 2a.l 2.6 1.1 1.1 3e.5 3 1.1 1.6 1 20.1 3 1 9n.1 b.1 1g.4 5 "
            + "1 n 445.g 6.e 8ug.b 3.2 1xc.4 1n.6 9.3 e4.2 14.1 de 1r.g 1s.1 1.1 cnf.3 1.6 1.1 2hq.1 1.3 3mk.19 2.m"
            + " f4.2 9.f 2.6 u.3 44.2 1iz.1i 4.1d 8 e m.4 1.e 11s.6 1.g 2.6 1.1 1.4 5.1p x 4g.d a8 1p.3 e3.4 72.1 k"
            + "g.6 31.7 23z.4 gx6p u.2n 3k.6n";
        case "bool:Cased": return
            "1t.p 6.p 1b a 4 5.m 1.u 1.5e 1.3 4.5r 1.z 7.1 u.4 2o 16.3 2.1 2.3 1 6 1.2 1 1.j 1.2a 1.3u 8.4l 1.11 "
            + "9.14 26v.11 1 5 2.16 1.3 io.2d 2.5 1oi.a 5.16 2.2 1s.5b 1s.7p 2.5 2.11 2.5 2.7 1 1 1 1.u 2.1g 1.6 1 "
            + "3.2 1.6 3.3 2.5 4.c 5.2 1.6 38 d g.c 2t 4 2.9 1 3.4 6 1 1 1.3 1.5 4 2.3 5.4 4 h.v 3.1 mp.1f 1ee.6c 6"
            + ".3 3.1 c.11 1 5 nwy.19 i.t 3o.2t 3.3 1.1p 2.1 1 1.7 l.4 1.2 mt.16 1.d 6.27 fnk.6 c.4 sp.p 6.p x1.27 "
            + "2o.z 4.z 38.a 1.e 1.6 1.1 1.a 1.e 1.6 1.1 cj 2.2 1.15 1.8 xx.1e d.1e 2l.l a.l 26y.1r gv4.1r k1s.2c 1"
            + ".1y 1.1 2 2.1 2.3 1.b 1 1.6 1.1s 1.3 2.7 1.6 1.r 1.3 1.4 1 3.6 1.9f 2.o 1.o 1.u 1.o 1.u 1.o 1.u 1.o "
            + "1.u 1.o 1.7 1f8.9 1.j 6.5 79.1p 1oy.1v 1kc.p 6.p 6.p";
        case "bool:Changes_When_Casefolded": return
            "1t.p 2i a.m 1.7 w 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 1 1 1 1 1 1 1 1.1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.1 1 1 1 1.1 1 1.1 1.2 2.3 1.1 1.2 3.1 1.1 1 1 1.1 1 2 1.1 1.2 "
            + "1 1.1 3 7.1 1.1 1.1 1 1 1 1 1 1 1 1 2 1 1 1 1 1 1 1 1 2.1 1 1.2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 7.1 1.1 2 1.3 1 1 1 1 6u 16 1 3 8 6 1.2 1 1.1 1.g 1.8 m c.2 3.1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1.1 2.1 1 1.1 2.1e 1c 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1.1 1 1 1 1 1 1 2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2.11 1c 26w.11 1 5 mi.5 1oi.9 6.16 2.2 8w 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 5.1 2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 9.7 8.5 a.7 8.7 8.5 b 1 1 1 8.7 g.1b 2.2 2.5 5.2 2.5 b.3 c.4 5.2 2.5 89 3.1 6 "
            + "19.f j mq.p 1f4.1b 1c 1.2 2 1 1 1.3 1 2 8.2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 8 1 4 nyl 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 j 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 1 3r 1 1 1 1 1 1 3 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " a 1 1.1 1 1 1 1 4 1 2 1 3 1 1 1 1 1 1 1 1 1 1.4 1.4 1 1 1 1 1 1 1 1.3 1 1.1 3 5 1 1 1 o oq.27 fnk.6"
            + " c.4 sp.p xx.13 3s.z 4c.a 1.e 1.6 1.1 1d6.1e 4d.l 27u.v gw0.v o80.x";
        case "bool:Changes_When_Casemapped": return
            "1t.p 6.p 1m a.m 1.u 1.1r 1.2b 1.r 2.d 2.1 1 4.2k 1.h 6.q 1.1 1 1.1 3.1 1.3 1.4 2 1.1 2 7 2 1.1 3.5 5"
            + " a.1 4m 16.3 2.1 3.2 1 6 1.2 1 1.j 1.1a 3.w 1.4 1.3o 8.4l 1.11 a.12 26w.11 1 5 2.16 2.2 io.2d 2.5 1o"
            + "i.a 5.16 2.2 55 3 g 35.4b 2 1.39 2.5 2.11 2.5 2.7 1 1 1 1.u 2.1g 1.6 1 3.2 1.6 3.3 2.5 4.c 5.2 1.6 8"
            + "9 3.1 6 r h.v 3.1 mp.1f 1ee.34 1.1 1.1 7.2t 7.3 3.1 c.11 1 5 nwy.19 i.r 3q.d 2.1p 9.e 3.2 2.4 1.o 1."
            + "t 2.1 4.6 o.1 nw s.27 fnk.6 c.4 sp.p 6.p x1.27 2o.z 4.z 38.a 1.e 1.6 1.1 1.a 1.e 1.6 1.1 1c3.1e d.1e"
            + " 2l.l a.l 26y.1r gv4.1r o74.1v";
        case "bool:Changes_When_Lowercased": return
            "1t.p 2t.m 1.6 x 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 1 1 1 1 1 1 1 2 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.1 1 1 3.1 1 1.1 1.2 2.3 1.1 1.2 3.1 1.1 1 1 1.1 1 2 1.1 1.2 1 1.1 "
            + "3 7.1 1.1 1.1 1 1 1 1 1 1 1 1 2 1 1 1 1 1 1 1 1 2.1 1 1.2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 7.1 1.1 2 1.3 1 1 1 1 81 1 3 8 6 1.2 1 1.1 1.g 1.8 z 8 1 1 1 1 1 1 1 1 1 1 1 5 2 1.1"
            + " 2.1e 1c 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.1 1"
            + " 1 1 1 1 1 2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 2.11 289.11 1 5 k2.2d 1oz 6.16 2.2 8w 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9.7 8.5 a"
            + ".7 8.7 8.5 b 1 1 1 8.7 o.7 8.7 8.7 8.4 b.4 b.3 c.4 b.4 89 3.1 6 19.f j mq.p 1f4.1b 1c 1.2 2 1 1 1.3 "
            + "1 2 8.2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 8 1 4 nyl 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 j 1 1 1 1 1 1 1 1 1 1 1 1 1 3r 1 1 1 1 1"
            + " 1 3 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 a 1 1.1 1 1 1 1 4 1 2 1 3 1 1 1 1 1"
            + " 1 1 1 1 1.4 1.4 1 1 1 1 1 1 1 1.3 1 1.1 3 5 1 1 1 o h7v.p xx.13 3s.z 4c.a 1.e 1.6 1.1 1d6.1e 4d.l 2"
            + "7u.v gw0.v o80.x";
        case "bool:Changes_When_Titlecased": return
            "2p.p 1m 15.n 1.7 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 1 1 1 1 1 1 1.1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 1 1.2 2 1 2 3 5 2 3.2 2 2 1 1 2 4 2 3 1 2 3 1 4 1.1 1.1 1 1 1"
            + " 1 1 1 1 1 1.1 1 1 1 1 1 1 1 1 1.2 1 1 3 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 3 1 1 1 1 1 1 1 1 8 2"
            + ".1 1 4 1 1 1 1.5 1.1 1 1.1 3.1 1.3 1.4 2 1.1 2 7 2 1.1 3.5 5 a.1 4m 17 1 3 3.2 i r.y 1.1 3.2 1 1 1 1"
            + " 1 1 1 1 1 1 1 1.4 1 2 2 1g.1b 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 2 1 1 1 1 1 1.1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1d.12 2uo.5 1oi.8 1 6m 3 g 36 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1.6 5 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1.8 8.5 a.7 8.7 8.5 a.7 8.7 8.d 2.7 8.7 8.7 8.4 1.1 6 3.2 1.1 8.3 2.1 8.7 a.2 1.1 9i x.f 4 nf.p"
            + " 1fq.1b 1 3.1 1 1 1 6 2 a 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 1 8 1 4 c.11 1 5 nwz 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 j 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 3r 1 1 1 1 1 1 3 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 a 1 2 1 "
            + "1 1 1 4 4 1.1 2 1 1 1 1 1 1 1 1 1 b 1 1 1 1 1 1 1 4 1 2 3 5 1 1 q nw s.27 fnk.6 c.4 tl.p y5.13 3s.z "
            + "4b.a 1.e 1.6 1.1 1dv.1e 3h.l 27u.v gw0.v o82.x";
        case "bool:Changes_When_Uppercased": return
            "2p.p 1m 15.n 1.7 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 1 1 1 1 1 1 1.1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 1 1.2 2 1 2 3 5 2 3.2 2 2 1 1 2 4 2 3 1 2 3 1 5.1 1.1 1.1 1 1"
            + " 1 1 1 1 1 1.1 1 1 1 1 1 1 1 1 1.1 1.1 1 3 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 3 1 1 1 1 1 1 1 1 8"
            + " 2.1 1 4 1 1 1 1.5 1.1 1 1.1 3.1 1.3 1.4 2 1.1 2 7 2 1.1 3.5 5 a.1 4m 17 1 3 3.2 i r.y 1.1 3.2 1 1 1"
            + " 1 1 1 1 1 1 1 1 1.4 1 2 2 1g.1b 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 2 1 1 1 1 1 1.1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1d.12 288.16 2.2 l4.5 1oi.8 1 6m 3 g 36 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1.6 5 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1.8 8.5 a.7 8.7 8.5 a.7 8.7 8.d 2.1g 1.1 4 1 3.2 1.1 4 3.3 2.1 8.7 a.2 1.1 4 9d x.f"
            + " 4 nf.p 1fq.1b 1 3.1 1 1 1 6 2 a 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 8 1 4 c.11 1 5 nwz 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 j 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 3r 1 1 1 1 1 1 3 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 a"
            + " 1 2 1 1 1 1 4 4 1.1 2 1 1 1 1 1 1 1 1 1 b 1 1 1 1 1 1 1 4 1 2 3 5 1 1 q nw s.27 fnk.6 c.4 tl.p y5.1"
            + "3 3s.z 4b.a 1.e 1.6 1.1 1dv.1e 3h.l 27u.v gw0.v o82.x";
        case "bool:Dash": return
            "19 124 1f 2td sl 1l5.5 1p 13 f au 2dg 2 v.1 4 s ce j 33 14ls.1 11 a 4p 2u8 8u";
        case "bool:Default_Ignorable_Code_Point": return
            "4t ip jw 282.1 18z.1 2d.4 1kr.4 q.4 1d.f 3ck 14ez.f 6n 4g 27.8 119j.3 43z.7 h405.35r";
        case "bool:Deprecated": return
            "95 10p 1s3 1 1m1.1 1qd.5 jd.1 jh06";
        case "bool:Diacritic": return
            "2m 1 1z 6 4 2.1 dz.4e 1.7 5.5 h.1 4 9.1 71.4 5t 1j.g 1.q 1 1.1 1 3q.7 4.1 3q.1 4.1 3.2 1v.q 2j.a 1m."
            + "a y.1 3i.7 15.9 g.r 1p g 3.3 s 22 g 32 g 32 g 1b.2 1o g 7 3b 32 g 32 g 31.1 g 3g 33 c.5 1 2z d.4 23."
            + "1 r 1 1 4.1 1u.2 1.1 1q 34 1.1 14.1 4.4 p.6 1 a.1 jl.2 qc.1 u 44.a 9 9n.2 84 k.7 2 1c.e 2.a 2w f 12."
            + "8 1i.1 1m b.1 1u.1 1s.5 2a.o 4 6 2.2 1e.1q 2h.b 11.a cd 1.2 b.2 d.2 d.2 d.1 2k0.2 8t e2.5 2x.3 2n n7"
            + "6 c.1 1 s.1 2a.1 e.x 2u.2 31.1 c 11 47 r.h 1l.3 10 2n c 10 45.2 1t.3 1f 2s.4 9.2 3k.1 fn4 ld.f 7i 1 "
            + "1b 19.1 1v l8 wv.5 1.15 1.8 hp.2 4 4l.1 fv.5 12 q.4 b3.2 1y.a 1d.3 5c 15 20.1 3c.1 1q 24 9.2 2w.1 4y"
            + ".1 28.1 g o.6 3.4 2h.2 1.1 d.1 2n 3 3f.1 6z.1 3i 3a.1 37 7h.1 76.1 4 4c 2b i 29 bp 76 1.1 29 bt.1 n "
            + "44s.e 8ux 1xc.4 1n.6 fo.1 f6.g 28.1 cn2.3 1.6 1.1 64h.19 2.m f4.2 3.5 8.7 2.6 u.3 2v6.1p 5e.6 af 1p."
            + "3 la.1 kg.6 31.2 1.2";
        case "bool:Emoji": return
            "z 6 5.9 33 4 68d c 60 m 2i.5 f.1 a7.1 c 4m p.a 4.2 5j 6f.1 a 9 1m.3 1.4 9 2 2.1 2 4 2 1.1 2 3 3.1 8."
            + "2 5 1 5.b b.1 2 1.1 1 i 2.1 i.5 1 1.1 3.1 5 2.1 4.1 b.1 5.1 2 5.1 1 1.1 k.1 5.5 1.3 2 4 2 2.5 1 2 1 "
            + "1 6 3 6 a.1 f 2 4 1 4.2 1 b.1 1c.2 9 e e ac.1 cv.2 j.1 1f 4 yi c gp 1 2fze 5m 4g.1 c.1 e 2.9 23.p 1."
            + "1 n k 2.8 l.1 4u.x 2.33 2.1 1.2 2.2a 2.2 1.7a 1.1q b.5 1.n 7.1 2.7 c 2.3 2 4.1 d.1 2 8.1 9 5.2 c.2 8"
            + ".2 2 1 4 6 3 6.2d 1c.1x 5.7 2.2 4.9 3 1.1 3 2.9 6b.b 4 7v.1a 1.9 1.54 34.c 3.9 5.1j 7.e 2.a 6.8";
        case "bool:Emoji_Component": return
            "z 6 5.9 6ab 5x 17or 1c5y.p e3.4 14g.3 gw30.2n";
        case "bool:Emoji_Modifier": return
            "2qrf.4";
        case "bool:Emoji_Modifier_Base": return
            "7j1 63 g.3 2iyf 1o.2 2 2.2 39.1 2.a l.i 3 4.2 1.2 7 1 o 5l.1 4 l 4.1 4u.2 3.4 2b g.2 9 b fz 2 8.7 6 "
            + "9.9 2.2 1k 1p.1 1.1 1 h.2 1.c 6d.2 16.8";
        case "bool:Emoji_Presentation": return
            "6xm.1 5p.3 3 2 eh.1 l.1 1e.b 17 j d 8.1 h.1 5.1 8 5 l 7.1 1 4 2 7 4.1 s z 1 4.2 1 1p.2 o e nv.1 1f 4"
            + " 2hf2 5m 5a 2.9 23.p 1 o k 2.4 1.2 l.1 4u.w c.8 1.1x 1.l c.16 4.4 c.g 3 3.1y 1 1.56 2.1q d.3 1.n i q"
            + ".1 d 2e.2c 1c.1x 6 3.2 2.2 4.3 b.1 7.8 6b.b 4 7v.1a 1.9 1.54 34.c 3.9 5.1j 7.e 2.a 6.8";
        case "bool:Extended_Pictographic": return
            "4p 4 68d c 60 m 2i.5 f.1 a7.1 c 2n 1y p.a 4.2 5j 6f.1 a 9 1m.3 1.5 1.b 1.35 a.39 2.a 1 1 6 3 6 a.1 f"
            + " 2 4 1 4.2 1 b.4 19.2 9 e e ac.1 cv.2 j.1 1f 4 yi c gp 1 2fza.73 d.2 v 1o.5 c.1 e 2.9 i.1k r.e a k 2"
            + ".8 1.3 9.c1 5.8t 8.7d 1c.3j 38.b 2d.16 c.3 1k.7 a.5 14.7 u.29 c.1a 1.9 1.c8 74.sd";
        case "bool:Extender": return
            "53 ew.1 oe c9 hi 3t 2h kw 3j 1tv 1k gz b2 1w 3ux 17.4 2v.1 2l.2 lxy 16e qq m 3t 30 l.1 gor 1lc.1 157"
            + " r 4 xz 85 38.1 du.2 y7 fxl.1 ws.1 1 me0.1 xd no.2";
        case "bool:Grapheme_Base": return
            "w.2m x.c 1.gh 34.7 2.5 4.6 1 1.j 1.67 7.4l 1.11 2.1d 2.2 1a 1 2 2 9.q 4.5 h.9 b 1.19 l.f 1.2s 8 6.1 "
            + "2 4.v 2 1.t t.2g b e.16 9.6 3.n 4 9 3 7.e 1.o 5 1.a 5.u h.15 1l.1i 1 1.3 8.3 1.2 7.9 2.s 1.1 1.7 2.1"
            + " 2.l 1.6 1 3.3 3 1.1 6.1 2.1 1 d.1 1.2 4.n 5 1.5 4.1 2.l 1.6 1.1 1.1 1.1 4.2 o.3 1 7.9 2.2 1 c 1.8 1"
            + ".2 1.l 1.6 1.1 1.4 3.3 8 1.1 3 f.1 4.b 7 8.1 1.7 2.1 2.l 1.6 1.1 1.4 3 2 6.1 2.1 f.1 1.2 4.h b 1.5 3"
            + ".2 1.3 3.1 1 1.1 3.1 3.2 3.b 5 1.1 3.2 1.2 3 l.k 6.2 1.7 1.2 1.m 1.f 3 3.3 j.2 2 2.1 4.9 7.9 1.a 1.2"
            + " 1.m 1.9 1.4 3.1 2 1.1 o.1 1.1 4.9 1.2 e.a 1.2 1.14 2 1.1 5.2 1.2 1.1 4.2 1.9 4.p 2.1 1.h 3.n 1.8 1 "
            + "2.6 9.1 6.6 7.9 2.2 c.1b 1.1 b.7 8.c 11.1 1 1.4 1.n 1 1.9 1.1 9 2.4 1 9.9 2.3 w.n 2.q 1 1 1.d 1.z i "
            + "5 2.4 1d.7 1.5 1.c 11.18 4 6 2.1 2.o 2.3 3.f 4.c 1.1 2.5 1.e 1.13 1 5 2.ag 1.3 2.6 1 1.3 2.14 1.3 2."
            + "w 1.3 2.6 1 1.3 2.e 1.1k 1.3 2.1u 5.s 3.p 6.2d 2.5 2.ik 3.2g 7.h d.i 3.1 9.h e.c 1.2 f.1f 2 7.7 1.1 "
            + "b.8 3.9 6.9 6.a 5.9 6.2g 7.4 2.x 1 5.1x a.u 4.3 2.2 4.1 1.5 7 3.15 2.4 b.17 4.p 6.a 3.1k 2.1 3.1j 1 "
            + "9 1.1 8.5 d.9 6.9 6.d 2e.1b a.3 3.7 1.s 9.b 2.v 4.1 6.1j 1 2.2 1 d.1b 8.1 5.e 3.1p 5.16 2.a b d 7.3 "
            + "1.5 1.2 2 5.5b 1s.7p 2.5 2.11 2.5 2.7 1 1 1 1.u 2.1g 1.e 1.d 2.5 1.i 2.2 1.8 1.a 5.n 7.1c g.1 2.q 1."
            + "c 3.w 1r.3v 4.ih m.a l.1eb 2.v 1.9j 3.1 5.18 1 5 2.1j 7.1 f.m 9.6 1.6 1.6 1.6 1.6 1.6 1.6 1.6 x.2l y"
            + ".p 1.2g c.5x q.1l 6.f 1.2d 4.2s 5.16 1.2l 1.2d 9.1b 1.mlo 3.1i 9.9n k.1a 4 a.v 2.27 2.5 8.5p 2.1 1 1"
            + ".7 l.f 1.2 1.3 1.o 2.4 4.9 6.1j 8.1v a.b o.c 1.11 8.o b c.t 6.1b 1.1 4.1 2.1 1.c 1.a 4.6 1.o 1.14 6."
            + "1 2.1 b.2 1.7 1 2.9 2.v 1.1e 1 3.1 2.4 2 1 o.g 2.7 b.5 2.5 2.5 9.6 1.6 1.1n 4.38 1.1 1.3 3.9 6.8mb c"
            + ".m 4.1c 6is.a5 2.2x 12.6 c.4 5 1.n 1.4 1 1.1 1.1 1.3g g.cc 2.1h 7 w.f g.9 m.y 1.i 1.3 4.4 1.3q 4.4c "
            + "2.u 3.5 2.5 2.5 2.2 3.6 1.6 d.1 2.b 1.p 1.i 1.1 1.e 2.d y.3e 5.2 4.18 3.2f 1.c 3 1b.18 3n.s 3.1c g.q"
            + " 4.z 9.t 5.11 a.t 1.10 4.d 16.4d 2.9 6.z 4.z 4.13 8.1f b.b 1.e 1.6 1.1 1.a 1.e 1.6 1.1 3.1f c.8m 9.l"
            + " a.7 o.5 1.15 1.8 1x.5 2 1.17 1.1 3 2.m 1.1z 8.8 1c.i 1.1 5.w 3.q 5 1s.1j 4.j 2.1a f.3 1.2 1.s a.8 7"
            + ".8 7.1r w.10 6.b 9.1h 3.s 2.q 5.p 7.3 c.6 28.20 1j.1e d.1e 7.15 c.9 6.11 8.n 8.1 5s.u 1.15 3 2.1 g.2"
            + " 1n.13 8.l b.8 m.h 4.3 12.r k.m 9 1.1h f.6 4.t 1.1 2 c.1c 4.1 2.1 1.3 e.o 7.9 9.z 5 9.h 8.y 1.2 b.1f"
            + " 9 1.7 4.1 1.f 1.j b.h 1.r 3.1 4.5 1.1 1r.6 1 1.3 1.e 1.a 6.1a 1.2 d.9 8.1 1.7 2.1 2.l 1.6 1.1 1.4 3"
            + " 1 1.3 2.1 2.1 3 c.6 s.9 1 2 1.11 1 1.1 f 1.1 3 1.2 1.1 13.1j 8.1 3 1.k 1 1.2 u.1b 1.1 6 1.1 1 2 2.3"
            + " 8.9 4m.1a 1.1 6.3 2 2.q 10.1e 8.1 1 2.3 b.9 6.c j.16 1 1.1 8.1 6.9 6.j s.q 3 1.1 4 9.m 55.1a 9 2 2s"
            + ".2a c.7 2 2.7 1.1 1.n 1.4 1.1 6.3 1.2 9.9 1y.7 2.15 8.3 1.3 r a.13 6.1 4.7 9 6.1 3.19 d 2.8 d.20 7.9"
            + " 52.x e.9 6.8 1.11 e 1.5 a.s 3.v p 7 2 23.6 1.1 1.11 l 9.9 6.5 1.1 1.10 4.1 1 1 7.9 8m.i 2.3 9.e 1.z"
            + " 8.1 3.m 2e f.1d d.pm 2u.32 1.4 b.5f 218.2q d.tr h.5 p.32y 5.g6 5a1.t c.2 3.9 1c6.fs 7.u 1.9 4.28 1."
            + "9 6.t 7 a.1b 7.e a.9 1.6 1.k 5.i c0.1l 5i.2i 2t.22 5.1j b.c 1s.3 s.4qf 8.yd 15.9 6w7.3 1.6 1.1 1.82 "
            + "f t.2 2 e.3 8.az 1s4.2y 5.c 3.8 7.9 2 2 31c.6x 6.c3 4c.37 1o.6t a.12 2.1n 5.2 m.1 7.t 4.1o l.1t 3 3e"
            + ".j c.j c.2e 9.o 3r.2c 1.1y 1.1 2 2.1 2.3 1.b 1 1.6 1.1s 1.3 2.7 1.6 1.r 1.3 1.4 1 3.6 1.9f 2.83 2.fl"
            + " 1j.3 1e.7 1.d 1.6 vo.u 6.5 79.1p 42.18 a.6 2.9 4.1 8w.t i.17 4.9 5 cw.r 4.9 5y.t 2.a 4 dc.6 1.3 1.1"
            + " 1.e 1.5g 2.8 1c.1v 7 4.9 4.1 lt.1v 24.1o 5e.3 1.q 1.1 1 2 1.9 1.3 1 1 6 4 1 1 1.2 1.1 1 2 1 1 1 1 1"
            + ".1 1 2.3 1.6 1.3 1.3 1 1.9 1.g 5.2 1.4 1.g 1g.1 7i.17 4.2r c.e 2.e 1.e 1.10 a.4t 1k.s d.17 4.8 7.1 e"
            + ".5 4a.rb 4.g 3.c 3.3a 4.2m 6.b 4 f.b 4.1j 8.9 6.13 8.t 2.b 4.1 1q.9f c.d 2.c 3.9 5.1j 7.e 2.a 6.8 7."
            + "42 1.2t sm.wyn w.37d 6.65 2.4g1 e.5rk f.h9 1wi.f1 15u.3t6 5.38f";
        case "bool:Grapheme_Extend": return
            "lc.33 7n.6 7b.18 1 1.1 1.1 1 20.a 1c.k g 2t.6 2.5 2.1 1.3 z u.q 2j.a 1m.8 9 o.3 1.8 1.2 1.4 17.2 1n."
            + "8 16.n 1.v 1j 1 4.7 4 3.6 a.1 t 1m 1 2.3 8 9 a.1 q 2.1 1l 4.1 4.1 2.2 3 u.1 3 b.1 1l 4.4 1.1 4 k.1 m"
            + ".5 1 1m 1.1 1.3 8 7.2 a.1 u 1n 1 c 9 14 3 1j 1.2 5.2 1.3 7.1 b.1 t 1m 2.1 1 3.2 1.3 7.1 b.1 s.1 1l.1"
            + " 1 2.3 8 9 a.1 t 20 4 2.2 1 8 29 2.6 c.7 2q 2.8 b.6 21.1 r 1 1 1j.d 1.4 1.1 5.a 1.z 9 2u.3 1.5 1.1 2"
            + ".1 p.1 4.2 g.3 d 2.1 6 f jj.2 qa.3 s.2 t.1 u.1 1s.1 1.6 8 2.a 9 19.2 1 39.1 y 3a.2 4.1 9 6.2 63.1 2 "
            + "1m 1.6 1 1 2.7 6.9 2 1c.u 1d.3 1c.9 4.2 12.8 c.1 w.3 2.5 1k 1.1 3 1.4 1k.7 2.1 48.2 1.c 1.6 4 6 3.1 "
            + "5i.1r ek 5f.w 2da.2 3x 2o.v fe.5 2x.1 n9w.3 1.9 w.1 28.1 7k 3 4 p.1 5 47.1 q.h d 12.7 p.a 1 18.2 1c "
            + "2.3 2.1 2 10 1v.5 2.1 2.1 c 8 1b 1f 1.2 2.1 5.1 1 16.1 8 6m 2 4 fn4 kh.f g.f a6.1 gt 6a 45.4 1ae.2 1"
            + ".1 5.3 14.2 4 4l.1 fx.3 1t.4 8t.1 27.3 1y.a 1d.3 3f 1i.e 15 2.1 a.2 1d.3 2.1 7 1p.2 10.4 1.7 1q c.1 "
            + "1g.8 1 8.3 2 2n.2 2.3 6 2 4d 3.7 l.1 1l.1 1 1 c 9 e.6 3.4 1v 2.5 1 2 1.2 4.2 1 e.1 2d.7 2.2 1 n 29 2"
            + ".5 1 2 1.1 1.1 6j 2.3 6.1 1.1 r.1 2d.7 2 1.1 2y 1 2.7 2t 1 2.3 1.4 77.8 1.1 6t a.3 4 40.3 2.1 4 w.9 "
            + "14.5 2.3 8 9.5 2.2 1a.c 1.1 ba.6 1.5 1 2a.l 2.6 1.1 1.1 3e.5 3 1.1 1.6 1 20.1 3 1 9n.1 b.1 1g.4 5.2 "
            + "n 44l 6.e 8ug.b 3.2 1xc.4 1n.6 t4 1r.3 29 b.1 f57.1 3mp.19 2.m f2.4 3.5 8.7 2.6 u.3 44.2 1iz.1i 4.1d"
            + " 8 e m.4 1.e 11s.6 1.g 2.6 1.1 1.4 2s 4g.6 af 1p.3 e4.3 72.1 kg.6 31.6 gzbp.2n 3k.6n";
        case "bool:Grapheme_Link": return
            "1u5 3j 3j 3j 3j 3j 3j 3j 31.1 g 3g 33 3j 5l 50.1 1cp.1 u 4d i5 6b 2t.1 1y.1 3gr o7a 11 47 3y 30 8l 6"
            + "u imp 16u 15 e 1l 3d.1 3v 38 50 2q 3k.2 35 3j 70 3j 3a 38 7h 77.1 4h 2b i 29 bp 78.1 29 bt.1 d0s";
        case "bool:Hex_Digit": return
            "1c.9 7.5 q.5 1eax.9 7.5 q.5";
        case "bool:Hyphen": return
            "19 3j yk 3nf 1l5.1 2rp kj 14kn 4p 2f";
        case "bool:IDS_Binary_Operator": return
            "9gw.1 2.9 dt";
        case "bool:IDS_Trinary_Operator": return
            "9gy.1";
        case "bool:IDS_Unary_Operator": return
            "9ha.1";
        case "bool:ID_Compat_Math_Continue": return
            "4y.1 5 69i 3.a 1.e ab 4 m 2e8y p v p v p v p v p";
        case "bool:ID_Compat_Math_Start": return
            "6pu 4 m 2e8y p v p v p v p v p";
        case "bool:ID_Continue": return
            "1c.9 7.p 4 1.p 1b a 1 2 5.m 1.u 1.cp 4.b e.4 7 1 h.38 1.1 2.3 1 6.4 1 1.j 1.2a 1.3u 1.4 2.4l 1.11 2 "
            + "6.14 8.18 1 1.1 1.1 1 8.q 4.3 t.a 5.21 4.2t 1.7 2.9 1.i 2 g.1m 2.2s e.1h 4 2 2.19 i.r 4.a 5.n 1.5 8."
            + "22 1.3k 2.9 1.i 1.7 2.1 2.l 1.6 1 3.3 2.8 2.1 2.3 8 4.1 1.4 2.b a 1 2.2 1.5 4.1 2.l 1.6 1.1 1.1 1.1 "
            + "2 1.4 4.1 2.2 3 7.3 1 7.f b.2 1.8 1.2 1.l 1.6 1.1 1.4 2.9 1.2 1.2 2 f.3 2.9 9.6 1.2 1.7 2.1 2.l 1.6 "
            + "1.1 1.4 2.8 2.1 2.2 7.2 4.1 1.4 2.9 1 g.1 1.5 3.2 1.3 3.1 1 1.1 3.1 3.2 3.b 4.4 3.2 1.3 2 6 e.9 g.c "
            + "1.2 1.m 1.f 2.8 1.2 1.3 7.1 1.2 2 2.3 2.9 g.3 1.7 1.2 1.m 1.9 1.4 2.8 1.2 1.3 7.1 6.1 1.3 2.9 1.2 c."
            + "c 1.2 1.1e 1.2 1.4 5.3 7.4 2.9 a.5 1.2 1.h 3.n 1.8 1 2.6 3 4.5 1 1.7 6.9 2.1 d.1l 5.e 1.9 13.1 1 1.4"
            + " 1.n 1 1.m 2.4 1 1.6 1.9 2.3 w n.1 6.9 b 1 1 4.9 1.z 4.j 1.h 1.z 9 1l.21 6.25 2.11 1 5 2.16 1.98 1.3"
            + " 2.6 1 1.3 2.14 1.3 2.w 1.3 2.6 1 1.3 2.e 1.1k 1.3 2.1u 2.2 9.8 e.f g.2d 2.5 3.h7 2.g 1.p 5.22 3.a 7"
            + ".l 9.l b.j c.c 1.2 1.1 c.2b 3 4.1 2.9 x.2 1.a 6.2g 7.16 5.1x a.u 1.b 4.b a.13 2.4 b.17 4.p 6.a 11.r "
            + "4.1q 1.s 2.a 6.9 d 8.d 1.f 1d.24 3.9 h.8 c.37 c.1j 8.9 3.1c 2.a 5.16 2.2 g.2 1.12 5.et 2.5 2.11 2.5 "
            + "2.7 1 1 1 1.u 2.1g 1.6 1 3.2 1.6 3.3 2.5 4.c 5.2 1.6 f.1 1d.1 j s d g.c 1f.c 4 3.b h 4 2.9 1 2.5 6 1"
            + " 1 1.f 2.3 5.4 4 h.14 22f.6c 6.8 c.11 1 5 2.1j 7 f.n 9.6 1.6 1.6 1.6 1.6 1.6 1.6 1.6 1.v ed.2 p.e 1."
            + "4 2.4 4.2d 2.6 1.2m 5.16 1.2l h.v 1c.f e8.533 1s.h3g 1v.19 2.7g 3.r k.1b 4.9 1.36 11.8 2.2u 2.1u 2.1"
            + " 1 1.7 l.1h 4 j.1f c.1x a.9 6.n 3 1.1c 2.z c.s 3.1s e.a 6.u 1.1i 9.d 2.9 6.m 3.20 o.2 2.f 2.4 a.5 2."
            + "5 2.5 9.6 1.6 1.16 1.d 6.3e 1.1 2.9 6.8mb c.m 4.1c 6is.a5 2.2x 12.6 c.4 5.b 1.c 1.4 1 1.1 1.1 1.2z x"
            + ".a2 i.1r 2.1h 14.b 4.f g.f 3.1 o.2 w.4 1.3q j.9 7.p 4 1.p a.2h 3.5 2.5 2.5 2.2 z.b 1.p 1.i 1.1 1.e 2"
            + ".d y.3e 1x.1g 3s 3m.s 3.1c f v.v d.t 5.16 5.t 2.z 4.7 1.4 16.4d 2.9 6.z 4.z 4.13 8.1f c.a 1.e 1.6 1."
            + "1 1.a 1.e 1.6 1.1 3.1f c.8m 9.l a.7 o.5 1.15 1.8 1x.5 2 1.17 1.1 3 2.m a.m 9.u 1t.i 1.1 a.l a.p 1y.1"
            + "j 6.1 1s.3 1.1 5.7 1.2 1.s 2.2 4 w.s 3.s z.7 1.t p.1h a.l a.i d.h 32.20 1j.1e d.1e d.13 8.9 6.11 3.4"
            + " 1.m 6y.15 1.1 3.1 g.2 1j.w a 8.w v.l 16.k r.m 9.1y v.f 9.1n 7 d.o 7.9 6.1g 1.9 4.3 8.z 2 9.1w 4.3 1"
            + ".c 1 z.h 1.10 6.3 1q.6 1 1.3 1.e 1.9 7.1m 5.9 6.3 1.7 2.1 2.l 1.6 1.1 1.4 1.9 2.1 2.2 2 6 5.6 2.6 3."
            + "4 b.9 1 2 1.11 1.9 1 2 1.3 1.7 d.1 t.22 5.9 4.3 u.1x 1 8.9 4m.1h 2.8 n.5 y.1s 3 b.9 12.1k 7.9 6.j s."
            + "q 2.e 4.9 6.6 55.1m 2t.21 l.7 2 2.7 1.1 1.t 1.1 2.8 c.9 1y.7 2.19 2.7 1.1 r.1q 8 8.21 3 i.20 5j.w f."
            + "9 6.8 1.18 1.8 f.9 o.t 2.l 1.d 21.6 1.1 1.17 3 1.1 1.8 8.9 6.5 1.1 1.10 1.1 1.5 7.9 8m.m 9.g 1.14 3."
            + "4 d.a 2d 27.pl 2u.32 h.5f 218.2o f.tr g.l a.32y 5.g6 5a1.1l 1c6.fs 7.u 1.9 6.26 1.9 6.t 2.4 b.1i 9.3"
            + " c.9 9.k 5.i c0.18 3.9 5i.1r 3k.22 4.1k 7.g 1s.1 1.1 b.1 e.4qf 8.yd 15.9 6w7.3 1.6 1.1 1.82 f t.2 2 "
            + "e.3 8.az 1s4.2y 5.c 3.8 7.9 3.1 381.9 ee.19 2.m f2.4 3.5 8.7 2.6 u.3 44.2 cb.2c 1.1y 1.1 2 2.1 2.3 1"
            + ".b 1 1.6 1.1s 1.3 2.7 1.6 1.r 1.3 1.4 1 3.6 1.9f 2.o 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.7 2.1d e8"
            + ".1i 4.1d 8 e m.4 1.e uo.u 6.5 5x.6 1.g 2.6 1.1 1.4 5.1p x 34.18 3.d 2.9 4 8x.u h.1l d2.15 5y.16 dh.6"
            + " 1.3 1.1 1.e 1.5g b.6 15.23 4.9 x2.3 1.q 1.1 1 2 1.9 1.3 1 1 6 4 1 1 1.2 1.1 1 2 1 1 1 1 1.1 1 2.3 1"
            + ".6 1.3 1.3 1 1.9 1.g 5.2 1.4 1.g 2lw.9 sm.wyn w.37d 6.65 2.4g1 e.5rk f.h9 1wi.f1 15u.3t6 5.38f f9e8."
            + "6n";
        case "bool:ID_Start": return
            "1t.p 6.p 1b a 4 5.m 1.u 1.cp 4.b e.4 7 1 3l.4 1.1 2.3 1 6 1.2 1 1.j 1.2a 1.3u 8.4l 1.11 2 6.14 1z.q "
            + "4.3 19.16 z.1 1.2q 1 f.1 7.1 a.2 2 g 1.t t.2g b o.w 9.1 4 5.l 4 9 3 n.o 7.a 5.n 1.5 h.15 1m.1h 3 i 7"
            + ".9 f.f 4.7 2.1 2.l 1.6 1 3.3 3 g d.1 1.2 e.1 a 8.5 4.1 2.l 1.6 1.1 1.1 1.1 v.3 1 j.2 g.8 1.2 1.l 1.6"
            + " 1.1 1.4 3 i f.1 n b.7 2.1 2.l 1.6 1.1 1.4 3 u.1 1.2 f h 1.5 3.2 1.3 3.1 1 1.1 3.1 3.2 3.b m 1g.7 1."
            + "2 1.m 1.f 3 q.2 2 2.1 u 4.7 1.2 1.m 1.9 1.4 3 v.1 1.1 f.1 h.8 1.2 1.14 2 g 5.2 8.2 o.5 5.h 3.n 1.8 1"
            + " 2.6 1m.1b 1.1 c.6 1m.1 1 1.4 1.n 1 1.9 1.1 9 2.4 1 l.3 w 1r.7 1.z r.4 37.16 k g.5 4.3 3 3.1 7.2 4.c"
            + " c h.11 1 5 2.16 1.98 1.3 2.6 1 1.3 2.14 1.3 2.w 1.3 2.6 1 1.3 2.e 1.1k 1.3 2.1u 11.f g.2d 2.5 3.h7 "
            + "2.g 1.p 5.22 3.a 7.h d.i e.h e.c 1.2 f.1f z 4 1v.2g 7.14 1 5.1x a.u 1d.t 2.4 b.17 4.p 1i.m 9.1g 2a 2"
            + "l.1a h.7 1i.t d.1 a.17 q.z 15.2 a.z 2.a 5.16 2.2 15.3 1.5 1.1 3 5.5b 1s.7p 2.5 2.11 2.5 2.7 1 1 1 1."
            + "u 2.1g 1.6 1 3.2 1.6 3.3 2.5 4.c 5.2 1.6 38 d g.c 2t 4 2.9 1 2.5 6 1 1 1.f 2.3 5.4 4 h.14 22f.6c 6.3"
            + " 3.1 c.11 1 5 2.1j 7 g.m 9.6 1.6 1.6 1.6 1.6 1.6 1.6 1.6 fa.2 p.8 7.4 2.4 4.2d 4.4 1.2h 1.3 5.16 1.2"
            + "l h.v 1c.f e8.533 1s.h3g 1v.19 2.7g 3.f a.1 k.1a g.u 2.27 13.8 2.2u 2.1u 2.1 1 1.7 l.f 1.2 1.3 1.m t"
            + ".1f e.1d 1q.5 3 1.1 b.r a.m p.s 7.1a s g.4 1.9 a.4 1.14 n.2 1.7 k.m 3 3.1d 1 3.1 2.4 2 1 o.2 2.a 7.2"
            + " c.5 2.5 2.5 9.6 1.6 1.16 1.d 6.36 t.8mb c.m 4.1c 6is.a5 2.2x 12.6 c.4 5 1.9 1.c 1.4 1 1.1 1.1 1.2z "
            + "x.a2 i.1r 2.1h 14.b 38.4 1.3q 10.p 6.p b.2g 3.5 2.5 2.5 2.2 z.b 1.p 1.i 1.1 1.e 2.d y.3e 1x.1g 7f.s "
            + "3.1c 1b.v d.t 5.11 a.t 2.z 4.7 1.4 16.4d i.z 4.z 4.13 8.1f c.a 1.e 1.6 1.1 1.a 1.e 1.6 1.1 3.1f c.8m"
            + " 9.l a.7 o.5 1.15 1.8 1x.5 2 1.17 1.1 3 2.m a.m 9.u 1t.i 1.1 a.l a.p 1y.1j 6.1 1s f.3 1.2 1.s 16.s 3"
            + ".s z.7 1.r r.1h a.l a.i d.h 32.20 1j.1e d.1e d.z 12.r 9.m 6y.15 6.1 g.2 1n.s a 8.l 16.h 1a.k r.m c.1"
            + "g 1l.1 2 d.18 w.o q.z t 2 8.y 3 c.1b e.3 l 1 z.h 1.o j.1 1r.6 1 1.3 1.e 1.9 7.1a 12.7 2.1 2.l 1.6 1."
            + "1 1.4 3 i c.4 u.9 1 2 1.11 1 p 1 18.1g i.3 k.2 u.1b k.1 1 54.1a 15.3 10.1b k 1n.16 d 1z.q 11.6 55.17"
            + " 38.1r v.7 2 2.7 1.1 1.n f 1 2m.7 2.12 g 1 s a.13 7 l b.19 j i.20 5j.w v.8 1.10 h 1d.t 34.6 1.1 1.11"
            + " l p.5 1.1 1.v e 93.i f 1.c 1.x 3g 27.pl 2u.32 h.5f 218.2o f.tr h.5 p.32y 5.g6 5a1.t 1cy.fs 7.u h.26"
            + " h.t i.1b g.3 v.k 5.i c0.18 5v.1r 3k.22 5 1u.c 1s.1 1 s.4qf 8.yd 15.9 6w7.3 1.6 1.1 1.82 f t.2 2 e.3"
            + " 8.az 1s4.2y 5.c 3.8 7.9 4me.2c 1.1y 1.1 2 2.1 2.3 1.b 1 1.6 1.1s 1.3 2.7 1.6 1.r 1.3 1.4 1 3.6 1.9f"
            + " 2.o 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.7 1f8.u 6.5 79.1p 42.18 a.6 g 8x.t i.17 dg.r 6c.t 2 dr.6 "
            + "1.3 1.1 1.e 1.5g 1n.1v 7 xg.3 1.q 1.1 1 2 1.9 1.3 1 1 6 4 1 1 1.2 1.1 1 2 1 1 1 1 1.1 1 2.3 1.6 1.3 "
            + "1.3 1 1.9 1.g 5.2 1.4 1.g 3es.wyn w.37d 6.65 2.4g1 e.5rk f.h9 1wi.f1 15u.3t6 5.38f";
        case "bool:Ideographic": return
            "9hi.1 p.8 e.2 qt.533 1s.g73 hkw.a5 2.2x n4a r.4qf 8.yd 15.9 76v.az f7o.wyn w.37d 6.65 2.4g1 e.5rk f."
            + "h9 1wi.f1 15u.3t6 5.38f";
        case "bool:InCB": return
            "lc.33 7n.6 7b.18 1 1.1 1.1 1 20.a 1c.k g 2t.6 2.5 2.1 1.3 z u.q 2j.a 1m.8 9 o.3 1.8 1.2 1.4 17.2 1n."
            + "8 16.n 1.v i.11 1 4.7 4 3.e 2.1 k.7 1 j.j 1.6 1 3.3 2 1 2.3 8 9 4.1 1 2.1 c.1 c 2.1 1l 4.1 4.1 2.2 3"
            + " u.1 3 b.1 i.j 1.6 1.1 1.4 2 4.4 1.1 4 k.1 l.6 1 j.j 1.6 1.1 1.4 2 1.1 1.3 8 7.2 4.1 1 2.1 d g 1n 1 "
            + "c 9 14 3 g.j 1.f 2 1.2 5.2 1.3 7.1 1.2 7.1 t 1m 2.1 1 3.2 1.3 7.1 b.1 s.1 j.13 1 2.3 8 9 a.1 t 20 4 "
            + "2.2 1 8 29 2.6 c.7 2q 2.8 b.6 21.1 r 1 1 1j.d 1.4 1.1 5.a 1.z 9 2u.3 1.5 1.1 2.1 p.1 4.2 g.3 d 2.1 6"
            + " f jj.2 qa.3 s.2 t.1 u.1 1s.1 1.6 8 2.a 9 19.2 1 39.1 y 3a.2 4.1 9 6.2 63.1 2 1m 1.6 1 1 2.7 6.9 2 1"
            + "c.u 1d.3 1c.9 4.2 12.8 c.1 w.3 2.5 1k 1.1 3 1.4 1k.7 2.1 48.2 1.c 1.6 4 6 3.1 5i.1r el 5e.w 2da.2 3x"
            + " 2o.v fe.5 2x.1 n9w.3 1.9 w.1 28.1 7k 3 4 p.1 5 47.1 q.h d 12.7 p.a 1 18.2 1c 2.3 2.1 2 10 1v.5 2.1 "
            + "2.1 c 8 1b 1f 1.2 2.1 5.1 1 16.1 8 6m 2 4 fn4 kh.f g.f a6.1 gt 6a 45.4 1ae.2 1.1 5.3 14.2 4 4l.1 fx."
            + "3 1t.4 8t.1 27.3 1y.a 1d.3 3f 1i.e 15 2.1 a.2 1d.3 2.1 7 1p.2 10.4 1.7 1q c.1 1g.8 1 8.3 2 2n.2 2.3 "
            + "6 2 4d 3.7 l.1 1l.1 1 1 c 9 e.6 3.4 1v 2.5 1 2 1.2 4.2 1 e.1 2d.7 2.2 1 n 29 2.5 1 2 1.1 1.1 6j 2.3 "
            + "6.1 1.1 r.1 2d.7 2 1.1 2y 1 2.7 2t 1 2.3 1.4 77.8 1.1 6t a.3 4 40.3 2.1 4 w.9 14.5 2.3 8 9.5 2.2 1a."
            + "c 1.1 ba.6 1.5 1 2a.l 2.6 1.1 1.1 3e.5 3 1.1 1.6 1 20.1 3 1 9n.1 b.1 1g.4 5.2 n 44l 6.e 8ug.b 3.2 1x"
            + "c.4 1n.6 t4 1r.3 29 b.1 f57.1 3mp.19 2.m f2.4 3.5 8.7 2.6 u.3 44.2 1iz.1i 4.1d 8 e m.4 1.e 11s.6 1.g"
            + " 2.6 1.1 1.4 2s 4g.6 af 1p.3 e4.3 72.1 kg.6 31.6 240.4 gx7k.2n 3k.6n";
        case "bool:Join_Control": return
            "6bw.1";
        case "bool:Logical_Order_Exception": return
            "2tc.4 3f.4 25s.2 2 smy.1 2 1.1";
        case "bool:Lowercase": return
            "2p.p 1b a 4 10.n 1.7 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.1 1 1 1 1 1 1 1 1.1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 1 1.2 2 1 2 3.1 4 2 3.2 2 2 1 1 2 1.1 1 2 3 1 2.1 2.2 6"
            + " 2 2 1 1 1 1 1 1 1 1.1 1 1 1 1 1 1 1 1 1.1 2 1 3 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1.6 2 2.1 1 4 1 1 1 1.1w 1.z 7.1 u.4 2o 17 1 3 2.3 i r.y 1.1 3.2 1 1 1 1 1 1 1 1 1 1 1 1.4 1 2 "
            + "2.1 1f.1b 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 "
            + "1 1 1 1 1 1.1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1c.14 287.16 1.3 l4.5 1oi.8 1 39.5b 1t 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.8 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.8 8"
            + ".5 a.7 8.7 8.5 a.7 8.7 8.d 2.7 8.7 8.7 8.4 1.1 6 3.2 1.1 8.3 2.1 8.7 a.2 1.1 3d d g.c 31 3.1 3 r 4 4"
            + " 2.1 8.3 4 x.f 4 nf.p 1fq.1b 1 3.1 1 1 1 4 1.1 1.7 3 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.1 7 1 4 c.11 1 5 nwz 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 j 1 1 1 1 1 1 1 1 1 1 1 1 1.2 3p 1 1 1 1 1 1.2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1.9 1 1 2 1 1 1 1 4 1 2 1.2 1 1 1 1 1 1 1 1 1 1 5 5 1 1 1 1 1 1 1 4 1 2 3 1 1"
            + " 1 1 1 m.2 1 1.2 mt.16 1.d 6.27 fnk.6 c.4 tl.p y5.13 3s.z 4b.a 1.e 1.6 1.1 cj 2.2 1.15 1.8 zp.1e 3h."
            + "l 27u.v gw0.v k2i.p q.6 1.h q.p q.3 1 1.6 1.a q.p q.p q.p q.p q.p q.p q.p q.p q.r s.o 1.5 q.o 1.5 q."
            + "o 1.5 q.o 1.5 q.o 1.5 1 1f8.9 1.j 6.5 79.1p 1pw.x";
        case "bool:Math": return
            "17 g.2 v t 1 19 4 11 v k8.2 2 q.1 2.2 en.2 559 r.2 b 3 d e.3 l.4 b.4 1t.c 4 3.1 4.4 i 4 2.9 1 2.5 6 "
            + "3.1 2.1 1.2 1.5 3.d 1 1w.n 1.5 1.1 4.1 4.v 1 6.1 e.7f 8.3 k.1 2i u.q 1 o b.6 cd.1 c.9 4.5 4.1 2.1 3."
            + "4 e 1 2.5 b.7 5.1 1l 1 t.3 9.2 9c.1r 74.e7 1c.k 2.5 1524 mv.5 1 4i g.2 t 1 t 1 3n 6.3 2ox.1 1374.2c "
            + "1.1y 1.1 2 2.1 2.3 1.b 1 1.6 1.1s 1.3 2.7 1.6 1.r 1.3 1.4 1 3.6 1.9f 2.83 2.1d 4cg.3 1.q 1.1 1 2 1.9"
            + " 1.3 1 1 6 4 1 1 1.2 1.1 1 2 1 1 1 1 1.1 1 2.3 1.6 1.3 1.3 1 1.9 1.g 5.2 1.4 1.g 1g.1";
        case "bool:Modifier_Combining_Mark": return
            "190.1 2 3n 6 3.1 dd.1 1.2 3 v";
        case "bool:Noncharacter_Code_Point": return
            "1e4w.v em.1 1eke.1 1eke.1 1eke.1 1eke.1 1eke.1 1eke.1 1eke.1 1eke.1 1eke.1 1eke.1 1eke.1 1eke.1 1eke"
            + ".1 1eke.1 1eke.1 1eke.1";
        case "bool:Other_Alphabetic": return
            "n9 t.c g0.d 1 1.1 1.1 1 20.a 1c.c 1.6 g 2t.6 4.3 2.1 4 z u.f 2u.a 2t.1 3.8 1.2 1.3 2y 1o.b 3.6 6.j 1"
            + "i.1 2.e 1.1 5.2 a.1 t.2 1m.6 2.1 2.1 a a.1 t.2 1m.4 4.1 2.1 4 u.1 3 b.2 1m.7 1.2 1.1 l.1 m.2 4.2 1m."
            + "6 2.1 2.1 9.1 a.1 u 1n.4 3.2 1.2 a 14.4 1l.6 1.2 1.2 8.1 b.1 t.2 1m.6 1.2 1.2 8.1 b.1 f c.3 1m.6 1.2"
            + " 1.2 a a.1 t.2 23.5 1 1.7 i.1 1p 2.6 i 2r 2.5 1.1 g 4j.i 9.a 1.z 32.b 1 2.3 n.3 4.2 1.2 2.6 3.3 d.b "
            + "1 a.3 19w.1 u.1 u.1 u.1 1u.i 58.1 y 3a.b 4.8 66.4 1l.9 2.j 22.1 b.2 1d.4 1c.e 1o.2 u.8 2.1 1l.a 1e.i"
            + " bg.x 1c1.1f 1rq.v nsk.7 y.1 9u 8 n.4 2g.1 1e.f 1 1l 12.4 s.b 19.3 1c.b 11 1v.d c 8.1 19.2 1e 1.2 2."
            + "1 5 18.4 5 6l.7 fn7 1nb.4 1ae.2 1.1 5.3 lw.3 1t 8x.1 27 77.2 1h.d 19.1 b.2 19.8 9 1p.2 10.b i.1 1l.2"
            + " 1c.c e.1 2k.8 2 6 2 4d.9 n.3 1m.6 2.1 2.1 a a.1 2c.8 1 2 1.3 1.1 2v.c 1.2 2y.h 6l.6 2.6 t.1 2a.e 1 "
            + "2y.a 2v.d 75.c 6v.5 1.1 2.1 3 1 3y.6 2.5 4 s.9 16.4 1.3 i.a 1a.d bb.7 1.6 2b.l 1.d 3e.5 3 1.1 1.2 1 "
            + "3 1u.4 1.1 1.3 9o.3 9.1 1 1c.6 3.2 d0d.g 2sg 1.1i 7.3 2l.1 f58 6zl.6 1.g 2.6 1.1 1.4 2s 1pz 1k8.p 6."
            + "p 6.p";
        case "bool:Other_Default_Ignorable_Code_Point": return
            "nj 2rz.1 18z.1 1pr 3cu 14qj 27.8 i9dz 1.t 2o.3j 6o.2rz";
        case "bool:Other_Grapheme_Extend": return
            "1xa o 9y o 2u o 6g 1 4.1 1.1 9.1 2v o 3b f 1th u sg 5 1 5.1 2t 1z.1 t4 36p.1 nxf 30 gyl.1 3kw 38 7c "
            + "e 9 2o 9 2 1.2 5 68 c 6p 7a hl c 16r fxq.1 j8z.1 6.5 h419.2n";
        case "bool:Other_ID_Continue": return
            "53 jz 34x.8 19k 181.1 3cd 14rt";
        case "bool:Other_ID_Start": return
            "4ud.1 1ox l 31o.1";
        case "bool:Other_Lowercase": return
            "4q f dx.8 7.1 u.4 2o 1g 2o1 2en.1q d y.10 j5 d g.c 5v.f nk.p 1hu.1 o4e.1 5u 3l.2 3.1 o2.3 9 i6u 2.2 "
            + "1.15 1.8 16r9.1p";
        case "bool:Other_Math": return
            "2m oh.2 2 q.1 2.1 5k0 r.2 b w.3 o.1 e.1 1t.c 4 3.1 4.4 i 4 2.9 1 3.4 6 3.1 2.1 1.2 1.5 3.3 5.4 23.4 "
            + "2.3 1.1 1.1 1 1.4 2.1 4.1 4.h 2.1 1 1.6 1 6.1 82.3 4o.1 1 o h cd.1 c.8 5.4 5.1 2.1 3.4 e 1 2.5 o.1 1"
            + "l 1 t.3 9.1 9i.1 v.9 b7.l 1r.3 w.1 15yb 1 4 5v 1 160x.2c 1.1y 1.1 2 2.1 2.3 1.b 1 1.6 1.1s 1.3 2.7 1"
            + ".6 1.r 1.3 1.4 1 3.6 1.9f 2.o 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.7 2.1d 4cg.3 1.q 1.1 1 2 1.9 1.3"
            + " 1 1 6 4 1 1 1.2 1.1 1 2 1 1 1 1 1.1 1 2.3 1.6 1.3 1.3 1 1.9 1.g 5.2 1.4 1.g";
        case "bool:Other_Uppercase": return
            "6lc.f na.p 2ixs.p 6.p 6.p";
        case "bool:Pattern_Syntax": return
            "x.e a.6 q.3 1 q.3 y.6 1 1.1 1 1.1 4 4 3 n v 654.n 8.e 2.i 1.9 8h.jz 4g.hh u.vf e8.3j ap.2 4.o f 14i5"
            + ".1 79.1";
        case "bool:Pattern_White_Space": return
            "9.4 i 2s 688.1 o.1";
        case "bool:Prepended_Concatenation_Mark": return
            "16o.5 5z 1d ao.1 28 1g4a f";
        case "bool:Quotation_Mark": return
            "y 4 3n f 670.7 p.1 2rr cp.3 d.2 14pt.3 59 4 2i.1";
        case "bool:Radical": return
            "96o.p 1.2g c.5x";
        case "bool:Regional_Indicator": return
            "2qcm.p";
        case "bool:Sentence_Terminal": return
            "x c g 11l 43.2 50 17.2 6u 1p 1 3.1 85.1 1d0.1 ly 4.1 lh 5i.1 4d.1 19 5 8q.1 9u.3 4i.1 a.1 2.1 t.2 57"
            + ".1 1t.1 pw n.1 9.2 2i7.2 8i d m.1 bx n3w 7i.1 6b 3 am.1 2e.1 2n 48.1 43.2 40.1 6x g86 2.1 1n 3.1 4p "
            + "c g 1t 25w.1 zh.4 18.3 59.1 39.3 3j.2 3l.1 6 g.1 2g.1 1.1 30 8a.1 39.1 ad.1 5.e 2x.1 6x.2 ed 1 6z.1 "
            + "2f.1 bo.1 j8.1 22.1 euh.1 3p 1t.1 b fd.1 88 feu 5wo";
        case "bool:Soft_Dotted": return
            "2x.1 5g 7t u 1g k 8w 2q 1 4y1 1f d 3 3o 4d bp 5y.1 27m 2bol.1 1e.1 1e.1 1e.1 1e.1 1e.1 1e.1 1e.1 1e."
            + "1 1e.1 1e.1 1e.1 1e.1 1om 8h.1 q";
        case "bool:Terminal_Punctuation": return
            "x a 1 b.1 3 n2 8 e9 1l 20 e 1.2 50 17.a 1 6j.1 1i.5 1.7 v 79.1 z8.1 4s 4.5 8n.1 lx.7 lh 3g.2 1z.1 4d"
            + ".2 3 13.3 2.1 8q.1 9u.3 4i.1 a.1 1.2 t.2 57.4 1q.1 pw n.1 9.2 2i7.2 8i d 4 a 1.1 3.1 bw.1 n3v.1 7h.2"
            + " 6b.4 am.1 2e.1 2n 47.2 43.2 3j g.1 6x g86 2.1 1l.2 1.3 4p a 1 b.1 3 1t 2 u2 1c w6 5j 8m.1 48.5 1w.5"
            + " 2h.3 qg.4 18.3 59.6 34.3 3j.2 3l.1 6 g.1 2g.4 30 8a.1 39.2 c.1 9y.3 3.e 2x.1 6x.2 ed 1 6z.1 2f.1 4."
            + "1 bi.2 19 hx.1 22.1 10r.4 dtl.1 3p 1t.2 a fd.1 87.1 feu 5wn.3";
        case "bool:Unified_Ideograph": return
            "a9s.533 1s.g73 hse.1 1 1.1 a 1 1.1 2.2 1fpy.wyn w.37d 6.65 2.4g1 e.5rk f.h9 3he.3t6 5.38f";
        case "bool:Uppercase": return
            "1t.p 2t.m 1.6 x 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 1 1 1 1 1 1 1 2 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.1 1 1 3.1 1 1.1 1.2 2.3 1.1 1.2 3.1 1.1 1 1 1.1 1 2 1.1 1.2 1 1.1 "
            + "3 7 2 2 2 1 1 1 1 1 1 1 2 1 1 1 1 1 1 1 1 2 2 1.2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 7.1 1.1 2 1.3 1 1 1 1 81 1 3 8 6 1.2 1 1.1 1.g 1.8 z 2.2 3 1 1 1 1 1 1 1 1 1 1 1 5 2 1.1 2.1"
            + "e 1c 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.1 1 1 1"
            + " 1 1 1 2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 2.11 289.11 1 5 k2.2d 1oz 6.16 2.2 8w 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9.7 8.5 a.7 8"
            + ".7 8.5 b 1 1 1 8.7 20.3 c.3 c.3 c.4 b.3 7a 4 3.2 2.2 2 3.4 6 1 1 1.3 2.3 a.1 5 q.f j mq.p 1f4.1b 1c "
            + "1.2 2 1 1 1.3 1 2 8.2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 8 1 4 nyl 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 j 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 3r 1 1 1 1 1 1 3 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 a 1 1.1 1 1 1 1 4 1 2"
            + " 1 3 1 1 1 1 1 1 1 1 1 1.4 1.4 1 1 1 1 1 1 1 1.3 1 1.1 3 5 1 1 1 o h7v.p xx.13 3s.z 4c.a 1.e 1.6 1.1"
            + " 1d6.1e 4d.l 27u.v gw0.v k2o.p q.p q.p q 1.1 2 2.1 2.3 1.7 q.p q.1 1.3 2.7 1.6 r.1 1.3 1.4 1 3.6 r.p"
            + " q.p q.p q.p q.p q.p u.o x.o x.o x.o x.o x 3ed.x 1la.p 6.p 6.p";
        case "bool:Variation_Selector": return
            "4qz.2 1 19f4.f i9yo.6n";
        case "bool:White_Space": return
            "9.4 i 2s q 4bj 1vj.a t.1 5 1b 334";
        case "bool:XID_Continue": return
            "1c.9 7.p 4 1.p 1b a 1 2 5.m 1.u 1.cp 4.b e.4 7 1 h.38 1.1 3.2 1 6.4 1 1.j 1.2a 1.3u 1.4 2.4l 1.11 2 "
            + "6.14 8.18 1 1.1 1.1 1 8.q 4.3 t.a 5.21 4.2t 1.7 2.9 1.i 2 g.1m 2.2s e.1h 4 2 2.19 i.r 4.a 5.n 1.5 8."
            + "22 1.3k 2.9 1.i 1.7 2.1 2.l 1.6 1 3.3 2.8 2.1 2.3 8 4.1 1.4 2.b a 1 2.2 1.5 4.1 2.l 1.6 1.1 1.1 1.1 "
            + "2 1.4 4.1 2.2 3 7.3 1 7.f b.2 1.8 1.2 1.l 1.6 1.1 1.4 2.9 1.2 1.2 2 f.3 2.9 9.6 1.2 1.7 2.1 2.l 1.6 "
            + "1.1 1.4 2.8 2.1 2.2 7.2 4.1 1.4 2.9 1 g.1 1.5 3.2 1.3 3.1 1 1.1 3.1 3.2 3.b 4.4 3.2 1.3 2 6 e.9 g.c "
            + "1.2 1.m 1.f 2.8 1.2 1.3 7.1 1.2 2 2.3 2.9 g.3 1.7 1.2 1.m 1.9 1.4 2.8 1.2 1.3 7.1 6.1 1.3 2.9 1.2 c."
            + "c 1.2 1.1e 1.2 1.4 5.3 7.4 2.9 a.5 1.2 1.h 3.n 1.8 1 2.6 3 4.5 1 1.7 6.9 2.1 d.1l 5.e 1.9 13.1 1 1.4"
            + " 1.n 1 1.m 2.4 1 1.6 1.9 2.3 w n.1 6.9 b 1 1 4.9 1.z 4.j 1.h 1.z 9 1l.21 6.25 2.11 1 5 2.16 1.98 1.3"
            + " 2.6 1 1.3 2.14 1.3 2.w 1.3 2.6 1 1.3 2.e 1.1k 1.3 2.1u 2.2 9.8 e.f g.2d 2.5 3.h7 2.g 1.p 5.22 3.a 7"
            + ".l 9.l b.j c.c 1.2 1.1 c.2b 3 4.1 2.9 x.2 1.a 6.2g 7.16 5.1x a.u 1.b 4.b a.13 2.4 b.17 4.p 6.a 11.r "
            + "4.1q 1.s 2.a 6.9 d 8.d 1.f 1d.24 3.9 h.8 c.37 c.1j 8.9 3.1c 2.a 5.16 2.2 g.2 1.12 5.et 2.5 2.11 2.5 "
            + "2.7 1 1 1 1.u 2.1g 1.6 1 3.2 1.6 3.3 2.5 4.c 5.2 1.6 f.1 1d.1 j s d g.c 1f.c 4 3.b h 4 2.9 1 2.5 6 1"
            + " 1 1.f 2.3 5.4 4 h.14 22f.6c 6.8 c.11 1 5 2.1j 7 f.n 9.6 1.6 1.6 1.6 1.6 1.6 1.6 1.6 1.v ed.2 p.e 1."
            + "4 2.4 4.2d 2.1 2.2 1.2m 5.16 1.2l h.v 1c.f e8.533 1s.h3g 1v.19 2.7g 3.r k.1b 4.9 1.36 11.8 2.2u 2.1u"
            + " 2.1 1 1.7 l.1h 4 j.1f c.1x a.9 6.n 3 1.1c 2.z c.s 3.1s e.a 6.u 1.1i 9.d 2.9 6.m 3.20 o.2 2.f 2.4 a."
            + "5 2.5 2.5 9.6 1.6 1.16 1.d 6.3e 1.1 2.9 6.8mb c.m 4.1c 6is.a5 2.2x 12.6 c.4 5.b 1.c 1.4 1 1.1 1.1 1."
            + "2z x.3u 6.61 i.1r 2.1h 14.9 6.f g.f 3.1 o.2 x 1 3 1 1 1 1.3h j.9 7.p 4 1.p a.2h 3.5 2.5 2.5 2.2 z.b "
            + "1.p 1.i 1.1 1.e 2.d y.3e 1x.1g 3s 3m.s 3.1c f v.v d.t 5.16 5.t 2.z 4.7 1.4 16.4d 2.9 6.z 4.z 4.13 8."
            + "1f c.a 1.e 1.6 1.1 1.a 1.e 1.6 1.1 3.1f c.8m 9.l a.7 o.5 1.15 1.8 1x.5 2 1.17 1.1 3 2.m a.m 9.u 1t.i"
            + " 1.1 a.l a.p 1y.1j 6.1 1s.3 1.1 5.7 1.2 1.s 2.2 4 w.s 3.s z.7 1.t p.1h a.l a.i d.h 32.20 1j.1e d.1e "
            + "d.13 8.9 6.11 3.4 1.m 6y.15 1.1 3.1 g.2 1j.w a 8.w v.l 16.k r.m 9.1y v.f 9.1n 7 d.o 7.9 6.1g 1.9 4.3"
            + " 8.z 2 9.1w 4.3 1.c 1 z.h 1.10 6.3 1q.6 1 1.3 1.e 1.9 7.1m 5.9 6.3 1.7 2.1 2.l 1.6 1.1 1.4 1.9 2.1 2"
            + ".2 2 6 5.6 2.6 3.4 b.9 1 2 1.11 1.9 1 2 1.3 1.7 d.1 t.22 5.9 4.3 u.1x 1 8.9 4m.1h 2.8 n.5 y.1s 3 b.9"
            + " 12.1k 7.9 6.j s.q 2.e 4.9 6.6 55.1m 2t.21 l.7 2 2.7 1.1 1.t 1.1 2.8 c.9 1y.7 2.19 2.7 1.1 r.1q 8 8."
            + "21 3 i.20 5j.w f.9 6.8 1.18 1.8 f.9 o.t 2.l 1.d 21.6 1.1 1.17 3 1.1 1.8 8.9 6.5 1.1 1.10 1.1 1.5 7.9"
            + " 8m.m 9.g 1.14 3.4 d.a 2d 27.pl 2u.32 h.5f 218.2o f.tr g.l a.32y 5.g6 5a1.1l 1c6.fs 7.u 1.9 6.26 1.9"
            + " 6.t 2.4 b.1i 9.3 c.9 9.k 5.i c0.18 3.9 5i.1r 3k.22 4.1k 7.g 1s.1 1.1 b.1 e.4qf 8.yd 15.9 6w7.3 1.6 "
            + "1.1 1.82 f t.2 2 e.3 8.az 1s4.2y 5.c 3.8 7.9 3.1 381.9 ee.19 2.m f2.4 3.5 8.7 2.6 u.3 44.2 cb.2c 1.1"
            + "y 1.1 2 2.1 2.3 1.b 1 1.6 1.1s 1.3 2.7 1.6 1.r 1.3 1.4 1 3.6 1.9f 2.o 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1."
            + "u 1.o 1.7 2.1d e8.1i 4.1d 8 e m.4 1.e uo.u 6.5 5x.6 1.g 2.6 1.1 1.4 5.1p x 34.18 3.d 2.9 4 8x.u h.1l"
            + " d2.15 5y.16 dh.6 1.3 1.1 1.e 1.5g b.6 15.23 4.9 x2.3 1.q 1.1 1 2 1.9 1.3 1 1 6 4 1 1 1.2 1.1 1 2 1 "
            + "1 1 1 1.1 1 2.3 1.6 1.3 1.3 1 1.9 1.g 5.2 1.4 1.g 2lw.9 sm.wyn w.37d 6.65 2.4g1 e.5rk f.h9 1wi.f1 15"
            + "u.3t6 5.38f f9e8.6n";
        case "bool:XID_Start": return
            "1t.p 6.p 1b a 4 5.m 1.u 1.cp 4.b e.4 7 1 3l.4 1.1 3.2 1 6 1.2 1 1.j 1.2a 1.3u 8.4l 1.11 2 6.14 1z.q "
            + "4.3 19.16 z.1 1.2q 1 f.1 7.1 a.2 2 g 1.t t.2g b o.w 9.1 4 5.l 4 9 3 n.o 7.a 5.n 1.5 h.15 1m.1h 3 i 7"
            + ".9 f.f 4.7 2.1 2.l 1.6 1 3.3 3 g d.1 1.2 e.1 a 8.5 4.1 2.l 1.6 1.1 1.1 1.1 v.3 1 j.2 g.8 1.2 1.l 1.6"
            + " 1.1 1.4 3 i f.1 n b.7 2.1 2.l 1.6 1.1 1.4 3 u.1 1.2 f h 1.5 3.2 1.3 3.1 1 1.1 3.1 3.2 3.b m 1g.7 1."
            + "2 1.m 1.f 3 q.2 2 2.1 u 4.7 1.2 1.m 1.9 1.4 3 v.1 1.1 f.1 h.8 1.2 1.14 2 g 5.2 8.2 o.5 5.h 3.n 1.8 1"
            + " 2.6 1m.1b 1 d.6 1m.1 1 1.4 1.n 1 1.9 1 a 2.4 1 l.3 w 1r.7 1.z r.4 37.16 k g.5 4.3 3 3.1 7.2 4.c c h"
            + ".11 1 5 2.16 1.98 1.3 2.6 1 1.3 2.14 1.3 2.w 1.3 2.6 1 1.3 2.e 1.1k 1.3 2.1u 11.f g.2d 2.5 3.h7 2.g "
            + "1.p 5.22 3.a 7.h d.i e.h e.c 1.2 f.1f z 4 1v.2g 7.14 1 5.1x a.u 1d.t 2.4 b.17 4.p 1i.m 9.1g 2a 2l.1a"
            + " h.7 1i.t d.1 a.17 q.z 15.2 a.z 2.a 5.16 2.2 15.3 1.5 1.1 3 5.5b 1s.7p 2.5 2.11 2.5 2.7 1 1 1 1.u 2."
            + "1g 1.6 1 3.2 1.6 3.3 2.5 4.c 5.2 1.6 38 d g.c 2t 4 2.9 1 2.5 6 1 1 1.f 2.3 5.4 4 h.14 22f.6c 6.3 3.1"
            + " c.11 1 5 2.1j 7 g.m 9.6 1.6 1.6 1.6 1.6 1.6 1.6 1.6 fa.2 p.8 7.4 2.4 4.2d 6.2 1.2h 1.3 5.16 1.2l h."
            + "v 1c.f e8.533 1s.h3g 1v.19 2.7g 3.f a.1 k.1a g.u 2.27 13.8 2.2u 2.1u 2.1 1 1.7 l.f 1.2 1.3 1.m t.1f "
            + "e.1d 1q.5 3 1.1 b.r a.m p.s 7.1a s g.4 1.9 a.4 1.14 n.2 1.7 k.m 3 3.1d 1 3.1 2.4 2 1 o.2 2.a 7.2 c.5"
            + " 2.5 2.5 9.6 1.6 1.16 1.d 6.36 t.8mb c.m 4.1c 6is.a5 2.2x 12.6 c.4 5 1.9 1.c 1.4 1 1.1 1.1 1.2z x.3u"
            + " 6.61 i.1r 2.1h 14.9 3b 1 3 1 1 1 1.3h 10.p 6.p b.1j 2.u 3.5 2.5 2.5 2.2 z.b 1.p 1.i 1.1 1.e 2.d y.3"
            + "e 1x.1g 7f.s 3.1c 1b.v d.t 5.11 a.t 2.z 4.7 1.4 16.4d i.z 4.z 4.13 8.1f c.a 1.e 1.6 1.1 1.a 1.e 1.6 "
            + "1.1 3.1f c.8m 9.l a.7 o.5 1.15 1.8 1x.5 2 1.17 1.1 3 2.m a.m 9.u 1t.i 1.1 a.l a.p 1y.1j 6.1 1s f.3 1"
            + ".2 1.s 16.s 3.s z.7 1.r r.1h a.l a.i d.h 32.20 1j.1e d.1e d.z 12.r 9.m 6y.15 6.1 g.2 1n.s a 8.l 16.h"
            + " 1a.k r.m c.1g 1l.1 2 d.18 w.o q.z t 2 8.y 3 c.1b e.3 l 1 z.h 1.o j.1 1r.6 1 1.3 1.e 1.9 7.1a 12.7 2"
            + ".1 2.l 1.6 1.1 1.4 3 i c.4 u.9 1 2 1.11 1 p 1 18.1g i.3 k.2 u.1b k.1 1 54.1a 15.3 10.1b k 1n.16 d 1z"
            + ".q 11.6 55.17 38.1r v.7 2 2.7 1.1 1.n f 1 2m.7 2.12 g 1 s a.13 7 l b.19 j i.20 5j.w v.8 1.10 h 1d.t "
            + "34.6 1.1 1.11 l p.5 1.1 1.v e 93.i f 1.c 1.x 3g 27.pl 2u.32 h.5f 218.2o f.tr h.5 p.32y 5.g6 5a1.t 1c"
            + "y.fs 7.u h.26 h.t i.1b g.3 v.k 5.i c0.18 5v.1r 3k.22 5 1u.c 1s.1 1 s.4qf 8.yd 15.9 6w7.3 1.6 1.1 1.8"
            + "2 f t.2 2 e.3 8.az 1s4.2y 5.c 3.8 7.9 4me.2c 1.1y 1.1 2 2.1 2.3 1.b 1 1.6 1.1s 1.3 2.7 1.6 1.r 1.3 1"
            + ".4 1 3.6 1.9f 2.o 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.7 1f8.u 6.5 79.1p 42.18 a.6 g 8x.t i.17 dg.r"
            + " 6c.t 2 dr.6 1.3 1.1 1.e 1.5g 1n.1v 7 xg.3 1.q 1.1 1 2 1.9 1.3 1 1 6 4 1 1 1.2 1.1 1 2 1 1 1 1 1.1 1"
            + " 2.3 1.6 1.3 1.3 1 1.9 1.g 5.2 1.4 1.g 3es.wyn w.37d 6.65 2.4g1 e.5rk f.h9 1wi.f1 15u.3t6 5.38f";
        default: return null;
        }
    }

    private static String gcbSet(String name) {
        switch (name) {
        case "gcb:CR": return
            "d";
        case "gcb:Control": return
            "0.9 1.1 1.h 2n.w d 12m 3jl 1ks 2.1 o.6 1d.f 17yn 6o.b ab8.f qxs.3 43z.7 h405.v 2o.3j 6o.2rz";
        case "gcb:Extend": return
            "lc.33 7n.6 7b.18 1 1.1 1.1 1 20.a 1c.k g 2t.6 2.5 2.1 1.3 z u.q 2j.a 1m.8 9 o.3 1.8 1.2 1.4 17.2 1n."
            + "8 16.n 1.v 1j 1 4.7 4 3.6 a.1 t 1m 1 2.3 8 9 a.1 q 2.1 1l 4.1 4.1 2.2 3 u.1 3 b.1 1l 4.4 1.1 4 k.1 m"
            + ".5 1 1m 1.1 1.3 8 7.2 a.1 u 1n 1 c 9 14 3 1j 1.2 5.2 1.3 7.1 b.1 t 1m 2.1 1 3.2 1.3 7.1 b.1 s.1 1l.1"
            + " 1 2.3 8 9 a.1 t 20 4 2.2 1 8 29 2.6 c.7 2q 2.8 b.6 21.1 r 1 1 1j.d 1.4 1.1 5.a 1.z 9 2u.3 1.5 1.1 2"
            + ".1 p.1 4.2 g.3 d 2.1 6 f jj.2 qa.3 s.2 t.1 u.1 1s.1 1.6 8 2.a 9 19.2 1 39.1 y 3a.2 4.1 9 6.2 63.1 2 "
            + "1m 1.6 1 1 2.7 6.9 2 1c.u 1d.3 1c.9 4.2 12.8 c.1 w.3 2.5 1k 1.1 3 1.4 1k.7 2.1 48.2 1.c 1.6 4 6 3.1 "
            + "5i.1r ek 5f.w 2da.2 3x 2o.v fe.5 2x.1 n9w.3 1.9 w.1 28.1 7k 3 4 p.1 5 47.1 q.h d 12.7 p.a 1 18.2 1c "
            + "2.3 2.1 2 10 1v.5 2.1 2.1 c 8 1b 1f 1.2 2.1 5.1 1 16.1 8 6m 2 4 fn4 kh.f g.f a6.1 gt 6a 45.4 1ae.2 1"
            + ".1 5.3 14.2 4 4l.1 fx.3 1t.4 8t.1 27.3 1y.a 1d.3 3f 1i.e 15 2.1 a.2 1d.3 2.1 7 1p.2 10.4 1.7 1q c.1 "
            + "1g.8 1 8.3 2 2n.2 2.3 6 2 4d 3.7 l.1 1l.1 1 1 c 9 e.6 3.4 1v 2.5 1 2 1.2 4.2 1 e.1 2d.7 2.2 1 n 29 2"
            + ".5 1 2 1.1 1.1 6j 2.3 6.1 1.1 r.1 2d.7 2 1.1 2y 1 2.7 2t 1 2.3 1.4 77.8 1.1 6t a.3 4 40.3 2.1 4 w.9 "
            + "14.5 2.3 8 9.5 2.2 1a.c 1.1 ba.6 1.5 1 2a.l 2.6 1.1 1.1 3e.5 3 1.1 1.6 1 20.1 3 1 9n.1 b.1 1g.4 5.2 "
            + "n 44l 6.e 8ug.b 3.2 1xc.4 1n.6 t4 1r.3 29 b.1 f57.1 3mp.19 2.m f2.4 3.5 8.7 2.6 u.3 44.2 1iz.1i 4.1d"
            + " 8 e m.4 1.e 11s.6 1.g 2.6 1.1 1.4 2s 4g.6 af 1p.3 e4.3 72.1 kg.6 31.6 240.4 gx7k.2n 3k.6n";
        case "gcb:L": return
            "3cw.2n u0w.s";
        case "gcb:LF": return
            "a";
        case "gcb:LV": return
            "xz4 r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r "
            + "r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r "
            + "r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r "
            + "r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r "
            + "r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r "
            + "r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r "
            + "r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r "
            + "r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r r";
        case "gcb:LVT": return
            "xz5.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1."
            + "q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q 1.q";
        case "gcb:Prepend": return
            "16o.5 5z 1d ao.1 28 vf 1f8u f 6s.1 el 12l 1 6w 21.5 jg cb";
        case "gcb:Regional_Indicator": return
            "2qcm.p";
        case "gcb:SpacingMark": return
            "1s3 1j 2.2 8.3 1.1 1e.1 1n.1 6.1 2.1 1i 1m.2 1u 1m.2 8 1.1 1h.1 1o 6.1 2.1 36 1.1 3.2 1.2 1g.2 1p.3 "
            + "1p.1 1m 2 1.1 1a e.1 1n.1 5.2 1.2 1h.1 24.1 6.6 j.1 1r 3j 3u.1 1r 4x 9.1 p.1 18 1f5 7.7 1.1 9m.3 2.2"
            + " 4.1 1.5 68.1 1m 1 l.5 41 1l.3 1s u 4.1 1r 2.2 1 1h.7 8.1 4r l rhn.1 2 2g.1 1e.f 3y 1c 1c.1 4.1 2.1 "
            + "33.1 2.1 o 4d 2.1 5 6l.1 1.1 1.1 1 jrn 1 3j 19.2 4.1 37 o.1 1n 1c.2 9 e 2l.2 3.1 4s.2 v.1 1n 1.3 2.1"
            + " 2.1 l.1 2d.1 f 1.1 2v.2 8.1 3 2z.1 6 1.1 1 2 6m.1 6.3 2 35.2 8.1 1 31 1.1 32 7 79.2 9 6w.4 1.1 7 1 "
            + "3y.2 8.3 4 2c t.1 1q bb e 2y 7 2 5x.4 4.1 1 9q.1 c 1c.1 8.1 d0q.2 2sk.1i";
        case "gcb:T": return
            "3hk.2f 132j.1c";
        case "gcb:V": return
            "3fk.1z 1348.m tjw 3.3";
        case "gcb:ZWJ": return
            "6bx";
        default: return null;
        }
    }

    private static String wbSet(String name) {
        switch (name) {
        case "wb:ALetter": return
            "1t.p 6.p 1b a 4 5.m 1.u 1.db 6.x 34.4 1.1 2.3 1 6 1.2 1 1.j 1.2a 1.3u 8.4l 1.11 2.3 1 1.14 1 2w 18.1"
            + "6 z.1 1.2q 1 f.1 7.1 a.2 2 f.1 1.t t.2g b o.w 9.1 4 5.l 4 9 3 n.o 7.a 5.n 1.5 h.15 1m.1h 3 i 7.9 f.f"
            + " 4.7 2.1 2.l 1.6 1 3.3 3 g d.1 1.2 e.1 a 8.5 4.1 2.l 1.6 1.1 1.1 1.1 v.3 1 j.2 g.8 1.2 1.l 1.6 1.1 1"
            + ".4 3 i f.1 n b.7 2.1 2.l 1.6 1.1 1.4 3 u.1 1.2 f h 1.5 3.2 1.3 3.1 1 1.1 3.1 3.2 3.b m 1g.7 1.2 1.m "
            + "1.f 3 q.2 2 2.1 u 4.7 1.2 1.m 1.9 1.4 3 v.1 1.1 f.1 h.8 1.2 1.14 2 g 5.2 8.2 o.5 5.h 3.n 1.8 1 2.6 8"
            + "p 1r.7 1.z r.4 7n.11 1 5 2.16 1.98 1.3 2.6 1 1.3 2.14 1.3 2.w 1.3 2.6 1 1.3 2.e 1.1k 1.3 2.1u 11.f g"
            + ".2d 2.5 3.h7 2.g 1.p 5.22 3.a 7.h d.i e.h e.c 1.2 4v.2g 7.4 2.x 1 5.1x a.u 69.m 6m.1a h.7 1i.t d.1 a"
            + ".17 q.z 15.2 a.z 2.a 5.16 2.2 15.3 1.5 1.1 3 5.5b 1s.7p 2.5 2.11 2.5 2.7 1 1 1 1.u 2.1g 1.6 1 3.2 1."
            + "6 3.3 2.5 4.c 5.2 1.6 38 d g.c 2t 4 2.9 1 3.4 6 1 1 1.3 1.a 2.3 5.4 4 h.14 ml.1f 1ee.6c 6.3 3.1 c.11"
            + " 1 5 2.1j 7 g.m 9.6 1.6 1.6 1.6 1.6 1.6 1.6 1.6 28 d1 1h.1 5k.16 1.2l h.v ls0.wc 1v.19 2.7g 3.f a.1 "
            + "k.1a g.u 2.27 o.5h 2.1 1 1.7 l.f 1.2 1.3 1.m t.1f e.1d 1q.5 3 1.1 b.r a.m p.s 7.1a s 1c.14 n.2 1.7 4"
            + "4.a 7.2 c.5 2.5 2.5 9.6 1.6 1.1l 6.36 t.8mb c.m 4.1c 6x0.6 c.4 1k.2p x.a2 i.1r 2.1h 14.b 38.4 1.3q 1"
            + "0.p 6.p 1x.u 3.5 2.5 2.5 2.2 z.b 1.p 1.i 1.1 1.e 2.d y.3e 1x.1g 7f.s 3.1c 1b.v d.t 5.11 a.t 2.z 4.7 "
            + "1.4 16.4d i.z 4.z 4.13 8.1f c.a 1.e 1.6 1.1 1.a 1.e 1.6 1.1 3.1f c.8m 9.l a.7 o.5 1.15 1.8 1x.5 2 1."
            + "17 1.1 3 2.m a.m 9.u 1t.i 1.1 a.l a.p 1y.1j 6.1 1s f.3 1.2 1.s 16.s 3.s z.7 1.r r.1h a.l a.i d.h 32."
            + "20 1j.1e d.1e d.z 12.r 9.m 6y.15 6.1 g.2 1n.s a 8.l 16.h 1a.k r.m c.1g 1l.1 2 d.18 w.o q.z t 2 8.y 3"
            + " c.1b e.3 l 1 z.h 1.o j.1 1r.6 1 1.3 1.e 1.9 7.1a 12.7 2.1 2.l 1.6 1.1 1.4 3 i c.4 u.9 1 2 1.11 1 p "
            + "1 18.1g i.3 k.2 u.1b k.1 1 54.1a 15.3 10.1b k 1n.16 d 93.17 38.1r v.7 2 2.7 1.1 1.n f 1 2m.7 2.12 g "
            + "1 s a.13 7 l b.19 j i.20 5j.w v.8 1.10 h 1d.t 34.6 1.1 1.11 l p.5 1.1 1.v e 93.i f 1.c 1.x 3g 27.pl "
            + "2u.32 h.5f 218.2o f.tr h.5 p.32y 5.g6 5a1.t 1cy.fs 7.u h.26 h.t i.1b g.3 v.k 5.i c0.18 5v.1r 3k.22 5"
            + " 1u.c 1s.1 1 f18.2y 5.c 3.8 7.9 4me.2c 1.1y 1.1 2 2.1 2.3 1.b 1 1.6 1.1s 1.3 2.7 1.6 1.r 1.3 1.4 1 3"
            + ".6 1.9f 2.o 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.u 1.o 1.7 1f8.u 6.5 79.1p 42.18 a.6 g 8x.t i.17 dg.r 6c.t "
            + "2 dr.6 1.3 1.1 1.e 1.5g 1n.1v 7 xg.3 1.q 1.1 1 2 1.9 1.3 1 1 6 4 1 1 1.2 1.1 1 2 1 1 1 1 1.1 1 2.3 1"
            + ".6 1.3 1.3 1 1.9 1.g 5.2 1.4 1.g hg.p 6.p 6.p";
        case "wb:CR": return
            "d";
        case "wb:Double_Quote": return
            "y";
        case "wb:Extend": return
            "lc.33 7n.6 7b.18 1 1.1 1.1 1 20.a 1c.k g 2t.6 2.5 2.1 1.3 z u.q 2j.a 1m.8 9 o.3 1.8 1.2 1.4 17.2 1n."
            + "8 16.n 1.w 1i.2 1.h 1.6 a.1 t.2 1k 1.6 2.1 2.2 9 a.1 q 2.2 1k 1.4 4.1 2.2 3 u.1 3 b.2 1k 1.7 1.2 1.2"
            + " k.1 m.5 1.2 1k 1.6 2.1 2.2 7.2 a.1 u 1n.4 3.2 1.3 9 14.4 1j 1.6 1.2 1.3 7.1 b.1 t.2 1k 1.6 1.2 1.3 "
            + "7.1 b.1 f c.3 1j.1 1.6 1.2 1.3 9 a.1 t.2 1y 4.5 1 1.7 i.1 1p 2.6 c.7 2q 2.8 b.6 21.1 r 1 1 4.1 1d.j "
            + "1.1 5.a 1.z 9 2s.j n.3 4.2 1.2 2.6 3.3 d.b 1 a.3 jj.2 qa.3 s.2 t.1 u.1 1s.v 9 19.2 1 39.1 y 3a.b 4.b"
            + " 63.4 1l.9 1.s 2 1c.u 1d.4 1b.g 12.8 c.2 u.c 1k.d 1c.j 48.2 1.k 4 6 2.2 5i.1r ek 5f.w 2da.2 3x 2o.v "
            + "fe.5 2x.1 n9w.3 1.9 w.1 28.1 7k 3 4 n.4 4 2b.1 1e.h q.h d 12.7 p.c 18.3 1b.d 10 1v.d c 8.1 19.2 1e 1"
            + ".2 2.1 5.1 1 15.4 5.1 6k.7 1.1 fn4 kh.f g.f a6.1 gt 6a 45.4 1ae.2 1.1 5.3 14.2 4 4l.1 fx.3 1t.4 8t.1"
            + " 27.3 1y.a 1d.3 3e.2 1h.e 15 2.1 a.3 19.a 7 1p.2 10.d g.1 18 c.2 1c.d 8.3 1.1 2k.b 6 2 4d.b l.3 1j.1"
            + " 1.6 2.1 2.2 9 a.1 2.6 3.4 1v.8 1 2 1.3 1.4 1 e.1 2a.h n 29.j 6j.6 2.8 r.1 2a.g 2y.c 2t.e 74.e 6t.5 "
            + "1.1 2.3 1 1.1 3x.6 2.6 3 s.9 14.6 1.3 8 9.a 1a.f b9.7 1.7 2a.l 1.d 3e.5 3 1.1 1.6 1 1u.4 1.1 1.4 9n."
            + "3 9.1 1 1c.6 3.4 n 44l 6.e 8ug.h 1xc.4 1n.6 t4 1.1i 7.3 29 b.1 f57.1 3mp.19 2.m f2.4 3.5 8.7 2.6 u.3"
            + " 44.2 1iz.1i 4.1d 8 e m.4 1.e 11s.6 1.g 2.6 1.1 1.4 2s 4g.6 af 1p.3 e4.3 72.1 kg.6 31.6 240.4 gx7k.2"
            + "n 3k.6n";
        case "wb:ExtendNumLet": return
            "2n 6a7 f.1 j 17tq.1 o.2 6n";
        case "wb:Format": return
            "4t 12m 3jl 1kv.1 q.4 1d.4 1.9 17yn 6x.2 ab8.f qxs.3 43z.7 h406";
        case "wb:Hebrew_Letter": return
            "15c.q 4.3 1cfe 1.9 1.c 1.4 1 1.1 1.1 1.9";
        case "wb:Katakana": return
            "9ip.4 2t.1 3.2i 1.3 6o.f 5s.1a 1.2f 14b2.1j ytu.3 1.6 1.1 1 7z.2 1e e.3";
        case "wb:LF": return
            "a";
        case "wb:MidLetter": return
            "1m 3g jz d3 44 56a 17u3 1t 5g";
        case "wb:MidNum": return
            "18 e n6 ei 3m.1 2m az 4sr 17uz 3 53 e";
        case "wb:MidNumLet": return
            "1a 6ax.1 a 17vx 50 6";
        case "wb:Newline": return
            "b.1 3c 68y.1";
        case "wb:Numeric": return
            "1c.9 152.5 2i.9 1 35 i.9 5i.9 5i.1 28 3n.9 3a.9 3a.9 3a.9 3a.9 3a.9 3a.9 3a.9 3a.9 3a.9 2o.9 3a.9 1y"
            + ".9 7q.9 1y.9 1fq.9 12.9 8c.9 3k.a 4l.9 6.9 52.9 2e.9 3q.9 6.9 r7q.9 iu.9 12.9 5i.9 m.9 2e.9 ba.9 geu"
            + ".9 13a.9 1om.9 6.9 m4.9 25 f y.9 1o.9 40.9 7q.9 9i.9 3a.9 ae.9 2u.9 6.j 24.9 bq.9 2u.9 ie.9 2e.9 6u."
            + "9 1y.9 bq.9 d06.9 1t2.9 2e.9 3q.9 eu.9 iuu.9 250.1d 1ts.9 bq.9 dy.9 6v.9 np.9 3o6.9";
        case "wb:Regional_Indicator": return
            "2qcm.p";
        case "wb:Single_Quote": return
            "13";
        case "wb:WSegSpace": return
            "w 4f3 1vj.6 1.2 2c 334";
        case "wb:ZWJ": return
            "6bx";
        default: return null;
        }
    }

    private static String sbSet(String name) {
        switch (name) {
        case "sb:ATerm": return
            "1a 6b9 17vx 57";
        case "sb:CR": return
            "d";
        case "sb:Close": return
            "y 4.2 1d 1 t 1 19 f 2v2.3 1gd.1 1vf.7 p.1 a.1 1i.1 e.1 hl.3 t.1 ts.5 7.d 27.1 v.9 b7.l 1r.3 w.1 si.d"
            + " e.1 2.9 o i.7 bv.9 2.7 1.2 14im.1 5z.1 s.f 2.1 g.5 4p.1 1d 1 t 1 1.1 1.1 1csy.2";
        case "sb:Extend": return
            "lc.33 7n.6 7b.18 1 1.1 1.1 1 20.a 1c.k g 2t.6 2.5 2.1 1.3 z u.q 2j.a 1m.8 9 o.3 1.8 1.2 1.4 17.2 1n."
            + "8 16.n 1.w 1i.2 1.h 1.6 a.1 t.2 1k 1.6 2.1 2.2 9 a.1 q 2.2 1k 1.4 4.1 2.2 3 u.1 3 b.2 1k 1.7 1.2 1.2"
            + " k.1 m.5 1.2 1k 1.6 2.1 2.2 7.2 a.1 u 1n.4 3.2 1.3 9 14.4 1j 1.6 1.2 1.3 7.1 b.1 t.2 1k 1.6 1.2 1.3 "
            + "7.1 b.1 f c.3 1j.1 1.6 1.2 1.3 9 a.1 t.2 1y 4.5 1 1.7 i.1 1p 2.6 c.7 2q 2.8 b.6 21.1 r 1 1 4.1 1d.j "
            + "1.1 5.a 1.z 9 2s.j n.3 4.2 1.2 2.6 3.3 d.b 1 a.3 jj.2 qa.3 s.2 t.1 u.1 1s.v 9 19.2 1 39.1 y 3a.b 4.b"
            + " 63.4 1l.9 1.s 2 1c.u 1d.4 1b.g 12.8 c.2 u.c 1k.d 1c.j 48.2 1.k 4 6 2.2 5i.1r ek.1 5e.w 2da.2 3x 2o."
            + "v fe.5 2x.1 n9w.3 1.9 w.1 28.1 7k 3 4 n.4 4 2b.1 1e.h q.h d 12.7 p.c 18.3 1b.d 10 1v.d c 8.1 19.2 1e"
            + " 1.2 2.1 5.1 1 15.4 5.1 6k.7 1.1 fn4 kh.f g.f a6.1 gt 6a 45.4 1ae.2 1.1 5.3 14.2 4 4l.1 fx.3 1t.4 8t"
            + ".1 27.3 1y.a 1d.3 3e.2 1h.e 15 2.1 a.3 19.a 7 1p.2 10.d g.1 18 c.2 1c.d 8.3 1.1 2k.b 6 2 4d.b l.3 1j"
            + ".1 1.6 2.1 2.2 9 a.1 2.6 3.4 1v.8 1 2 1.3 1.4 1 e.1 2a.h n 29.j 6j.6 2.8 r.1 2a.g 2y.c 2t.e 74.e 6t."
            + "5 1.1 2.3 1 1.1 3x.6 2.6 3 s.9 14.6 1.3 8 9.a 1a.f b9.7 1.7 2a.l 1.d 3e.5 3 1.1 1.6 1 1u.4 1.1 1.4 9"
            + "n.3 9.1 1 1c.6 3.4 n 44l 6.e 8ug.h 1xc.4 1n.6 t4 1.1i 7.3 29 b.1 f57.1 3mp.19 2.m f2.4 3.5 8.7 2.6 u"
            + ".3 44.2 1iz.1i 4.1d 8 e m.4 1.e 11s.6 1.g 2.6 1.1 1.4 2s 4g.6 af 1p.3 e4.3 72.1 kg.6 31.6 gzbp.2n 3k"
            + ".6n";
        case "sb:Format": return
            "4t 12m 6q 3cu 1ks 2.1 q.4 1d.4 1.9 17yn 6x.2 ab8.f qxs.3 43z.7 h406";
        case "sb:LF": return
            "a";
        case "sb:Lower": return
            "2p.p 1b a 4 10.n 1.7 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.1 1 1 1 1 1 1 1 1.1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 1 1.2 2 1 2 3.1 4 2 3.2 2 2 1 1 2 1.1 1 2 3 1 2.1 2.2 6"
            + " 2 2 1 1 1 1 1 1 1 1.1 1 1 1 1 1 1 1 1 1.1 2 1 3 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1.6 2 2.1 1 4 1 1 1 1.1w 1.z 7.1 u.4 3w 1 3 2.3 i r.y 1.1 3.2 1 1 1 1 1 1 1 1 1 1 1 1.4 1 2 2.1"
            + " 1f.1b 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 1 1"
            + " 1 1 1 1.1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1c.14 29f l7.5 1oi.8 1 39.5b 1t 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.8 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.8 8.5 a.7 8.7"
            + " 8.5 a.7 8.7 8.d 2.7 8.7 8.7 8.4 1.1 6 3.2 1.1 8.3 2.1 8.7 a.2 1.1 3d d g.c 31 3.1 3 r 4 4 2.1 8.3 4"
            + " x.f 4 nf.p 1fq.1b 1 3.1 1 1 1 4 1.1 1.7 3 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.1 7 1 4 c.11 1 5 nwz 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 j 1 1 1 1 1 1 1 1 1 1 1 1 1.2 3p 1 1 1 1 1 1.2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 1 1.9 1 1 2 1 1 1 1 4 1 2 1.2 1 1 1 1 1 1 1 1 1 1 5 5 1 1 1 1 1 1 1 4 1 2 3 1 1 1 1 1 m.2"
            + " 1 1.2 mt.16 1.d 6.27 fnk.6 c.4 tl.p y5.13 3s.z 4b.a 1.e 1.6 1.1 cj 2.2 1.15 1.8 zp.1e 3h.l 27u.v gw"
            + "0.v k2i.p q.6 1.h q.p q.3 1 1.6 1.a q.p q.p q.p q.p q.p q.p q.p q.p q.r s.o 1.5 q.o 1.5 q.o 1.5 q.o "
            + "1.5 q.o 1.5 1 1f8.9 1.j 6.5 79.1p 1pw.x";
        case "sb:Numeric": return
            "1c.9 152.5 2i.9 1.1 34 i.9 5i.9 5i.1 28 3n.9 3a.9 3a.9 3a.9 3a.9 3a.9 3a.9 3a.9 3a.9 3a.9 2o.9 3a.9 "
            + "1y.9 7q.9 1y.9 1fq.9 12.9 8c.9 3k.a 4l.9 6.9 52.9 2e.9 3q.9 6.9 r7q.9 iu.9 12.9 5i.9 m.9 2e.9 ba.9 g"
            + "eu.9 13a.9 1om.9 6.9 m4.9 25 f y.9 1o.9 40.9 7q.9 9i.9 3a.9 ae.9 2u.9 6.j 24.9 bq.9 2u.9 ie.9 2e.9 6"
            + "u.9 1y.9 bq.9 d06.9 1t2.9 2e.9 3q.9 eu.9 iuu.9 250.1d 1ts.9 bq.9 dy.9 6v.9 np.9 3o6.9";
        case "sb:OLetter": return
            "cb 4.3 5s 10.6 6.b q 1 3p dg 3a.q 4.4 18.16 z.1 1.2q 1 f.1 7.1 a.2 2 g 1.t t.2g b o.w 9.1 4 5.l 4 9 "
            + "3 n.o 7.a 5.n 1.5 h.15 1m.1h 3 i 7.9 f.f 4.7 2.1 2.l 1.6 1 3.3 3 g d.1 1.2 e.1 a 8.5 4.1 2.l 1.6 1.1"
            + " 1.1 1.1 v.3 1 j.2 g.8 1.2 1.l 1.6 1.1 1.4 3 i f.1 n b.7 2.1 2.l 1.6 1.1 1.4 3 u.1 1.2 f h 1.5 3.2 1"
            + ".3 3.1 1 1.1 3.1 3.2 3.b m 1g.7 1.2 1.m 1.f 3 q.2 2 2.1 u 4.7 1.2 1.m 1.9 1.4 3 v.1 1.1 f.1 h.8 1.2 "
            + "1.14 2 g 5.2 8.2 o.5 5.h 3.n 1.8 1 2.6 1m.1b 1.1 c.6 1m.1 1 1.4 1.n 1 1.9 1.1 9 2.4 1 l.3 w 1r.7 1.z"
            + " r.4 37.16 k g.5 4.3 3 3.1 7.2 4.c c 1t.16 2.97 1.3 2.6 1 1.3 2.14 1.3 2.w 1.3 2.6 1 1.3 2.e 1.1k 1."
            + "3 2.1u 11.f 35.h7 2.g 1.p 5.22 3.a 7.h d.i e.h e.c 1.2 f.1f z 4 1v.2g 7.4 2.x 1 5.1x a.u 1d.t 2.4 b."
            + "17 4.p 1i.m 9.1g 2a 2l.1a h.7 1i.t d.1 a.17 q.z 15.2 a.z i.16 2.2 15.3 1.5 1.1 3 u2.3 1z.2 2.3 2av.1"
            + "j 7 g.m 9.6 1.6 1.6 1.6 1.6 1.6 1.6 1.6 28 d1.2 p.8 7.4 2.4 4.2d 6.2 1.2h 1.3 5.16 1.2l h.v 1c.f e8."
            + "533 1s.h3g 1v.19 2.7g 3.f a.1 1u g w.27 13.8 2w 6 2v 3.6 1.2 1.3 1.m t.1f e.1d 1q.5 3 1.1 b.r a.m p."
            + "s 7.1a s g.4 1.9 a.4 1.14 n.2 1.7 k.m 3 3.1d 1 3.1 2.4 2 1 o.2 2.a 7.2 c.5 2.5 2.5 9.6 1.6 41.y t.8m"
            + "b c.m 4.1c 6is.a5 2.2x 1v 1.9 1.c 1.4 1 1.1 1.1 1.2z x.a2 i.1r 2.1h 14.b 38.4 1.3q 2x.1j 2.u 3.5 2.5"
            + " 2.5 2.2 z.b 1.p 1.i 1.1 1.e 2.d y.3e 1x.1g 7f.s 3.1c 1b.v d.t 5.11 a.t 2.z 4.7 1.4 3e.25 2q.13 8.1f"
            + " 2k.1f c.8m 9.l a.7 p.1 3h.5 2 1.17 1.1 3 2.m a.m 9.u 1t.i 1.1 a.l a.p 1y.1j 6.1 1s f.3 1.2 1.s 16.s"
            + " 3.s z.7 1.r r.1h a.l a.i d.h 32.20 53.z 12.5 v 7k.15 6.1 g.2 1n.s a 8.l 16.h 1a.k r.m c.1g 1l.1 2 d"
            + ".18 w.o q.z t 2 8.y 3 c.1b e.3 l 1 z.h 1.o j.1 1r.6 1 1.3 1.e 1.9 7.1a 12.7 2.1 2.l 1.6 1.1 1.4 3 i "
            + "c.4 u.9 1 2 1.11 1 p 1 18.1g i.3 k.2 u.1b k.1 1 54.1a 15.3 10.1b k 1n.16 d 1z.q 11.6 55.17 5v.7 2 2."
            + "7 1.1 1.n f 1 2m.7 2.12 g 1 s a.13 7 l b.19 j i.20 5j.w v.8 1.10 h 1d.t 34.6 1.1 1.11 l p.5 1.1 1.v "
            + "e 93.i f 1.c 1.x 3g 27.pl 2u.32 h.5f 218.2o f.tr h.5 p.32y 5.g6 5a1.t 1cy.fs 7.u h.26 h.t i.1b g.3 v"
            + ".k 5.i c0.18 b7.22 5 1u.c 1s.1 1 s.4qf 8.yd 15.9 6w7.3 1.6 1.1 1.82 f t.2 2 e.3 8.az 1s4.2y 5.c 3.8 "
            + "7.9 6sw dx.18 a.6 g 8x.t i.17 dg.r 6c.t 2 dr.6 1.3 1.1 1.e 1.5g 3q xg.3 1.q 1.1 1 2 1.9 1.3 1 1 6 4 "
            + "1 1 1.2 1.1 1 2 1 1 1 1 1.1 1 2.3 1.6 1.3 1.3 1 1.9 1.g 5.2 1.4 1.g 3es.wyn w.37d 6.65 2.4g1 e.5rk f"
            + ".h9 1wi.f1 15u.3t6 5.38f";
        case "sb:SContinue": return
            "18.1 c.1 n6 da 4u.1 dm 361 5 1l6.1 358 14pa.1 1.1 s.1 t.1 2.1 2 a 4o.1 c.1 20";
        case "sb:STerm": return
            "x t 11l 43.2 50 17.2 6u 1p 1 3.1 85.1 1d0.1 ly 4.1 lh 5i.1 4d.1 19 5 8q.1 9u.3 4i.1 a.1 2.1 t.2 57.1"
            + " 1t.1 qk.1 9.2 2i7.2 8i d m.1 bx n3w 7i.1 6b 3 am.1 2e.1 2n 48.1 43.2 40.1 6x g86 2.1 1r.1 4p t 1t 2"
            + "5w.1 zh.4 18.3 59.1 39.3 3j.2 3l.1 6 g.1 2g.1 1.1 30 8a.1 39.1 ad.1 5.e 2x.1 6x.2 ed 1 6z.1 2f.1 bo."
            + "1 j8.1 22.1 euh.1 3p 1t.1 b fd.1 88 feu 5wo";
        case "sb:Sep": return
            "3p 68y.1";
        case "sb:Sp": return
            "9 1.1 j 3j 4bj 1vj.a 10 1b 334";
        case "sb:Upper": return
            "1t.p 2t.m 1.6 x 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 2 1 1 1 1 1 1 1 2 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1.1 1 1 3.1 1 1.1 1.2 2.3 1.1 1.2 3.1 1.1 1 1 1.1 1 2 1.1 1.2 1 1.1 "
            + "3 7.1 1.1 1.1 1 1 1 1 1 1 1 1 2 1 1 1 1 1 1 1 1 2.1 1 1.2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 7.1 1.1 2 1.3 1 1 1 1 81 1 3 8 6 1.2 1 1.1 1.g 1.8 z 2.2 3 1 1 1 1 1 1 1 1 1 1 1 5 2"
            + " 1.1 2.1e 1c 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + ".1 1 1 1 1 1 1 2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1"
            + " 1 1 1 1 1 2.11 289.11 1 5 k2.2d 1oz ae 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 9.7 8.5 a.7 8."
            + "7 8.5 b 1 1 1 8.7 o.7 8.7 8.7 8.4 b.4 b.3 c.4 b.4 79 4 3.2 2.2 2 3.4 6 1 1 1.3 2.3 a.1 5 q.f j mq.p "
            + "1f4.1b 1c 1.2 2 1 1 1.3 1 2 8.2 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 8 1 4 nyl 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 j 1 1 1 1 1 1 1 "
            + "1 1 1 1 1 1 3r 1 1 1 1 1 1 3 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 a 1 1.1 1 1"
            + " 1 1 4 1 2 1 3 1 1 1 1 1 1 1 1 1 1.4 1.4 1 1 1 1 1 1 1 1.3 1 1.1 3 5 1 1 1 o h7v.p xx.13 3s.z 4c.a 1"
            + ".e 1.6 1.1 1d6.1e 4d.l 27u.v gw0.v k2o.p q.p q.p q 1.1 2 2.1 2.3 1.7 q.p q.1 1.3 2.7 1.6 r.1 1.3 1.4"
            + " 1 3.6 r.p q.p q.p q.p q.p q.p u.o x.o x.o x.o x.o x 3ed.x 1la.p 6.p 6.p";
        default: return null;
        }
    }

    private static String ageSet(String name) {
        switch (name) {
        case "age:V1_1": return
            "0.dx 4.t 1k.2g 7.1a 1.9 m.1x q.1 i.1 4 3 5.6 1 1.j 1.17 1.6 3 1 1 1 1.h d.b 1.1t 1.b 1.14 9.1g 2.1 2"
            + ".1 3.r 2.7 2.1 1j.11 2.6 1.12 1 12.9 1.8 c.q 5.4 n e 3 1.p 5.i d.d 2.1z 2.4 1.e 1.t 2.9 ef.2 1.1g 2."
            + "h 2.4 3.o g.2 1.7 2.1 2.l 1.6 1 3.3 2 1.6 2.1 2.2 9 4.1 1.4 2.k 7 2.5 4.1 2.l 1.6 1.1 1.1 1.1 2 1.4 "
            + "4.1 2.2 b.3 1 7.e c.2 1.6 1 1.2 1.l 1.6 1.1 1.4 2.9 1.2 1.2 2 f 5.9 h.2 1.7 2.1 2.l 1.6 1.1 2.3 2.7 "
            + "3.1 2.2 8.1 4.1 1.2 4.a h.1 1.5 3.2 1.3 3.1 1 1.1 3.1 3.2 3.7 1.2 4.4 3.2 1.3 9 f.b e.2 1.7 1.2 1.m "
            + "1.9 1.4 4.6 1.2 1.3 7.1 9.1 4.9 i.1 1.7 1.2 1.m 1.9 1.4 4.6 1.2 1.3 7.1 7 1.1 4.9 i.1 1.7 1.2 1.m 1."
            + "f 4.5 2.2 1.3 9 8.1 4.9 41.1l 4.s 11.1 1 2.1 1 2 6.3 1.6 1.2 1 1 2.1 1.c 1.2 2.4 1 1.5 2.9 2.1 ci.11"
            + " a.12 4 4.2h 5.1v 5.29 2di.4a 5.2h 6.l 2.5 2.11 2.5 2.7 1 1 1 1.u 2.1g 1.e 1.d 2.5 1.i 2.2 1.8 1.1a "
            + "1.m z.6 3.q h.a 11.h u.1k q.1b d.2i l.6p e 1.3c 3p.10 r.a l.3u l.45 a.27 g.j 6.2d 41.3 1.3 2.r 1.y 1"
            + " 1.3 3 1.6 2.6 e.u 3.n 1.d 1mp.1j 7 1.2b 4.5 2.2l 6.13 4.2l 1.f 2o.s 3.z s.r 3.1d f.b 4.1a 1.3a 4.2q"
            + " 2.u 54x.g4l cpm.565 5u.6 c.4 6.o 1.4 1 1.1 1.1 1.2z x.a4 g.1r 2.1h 14.b 10.3 c.k 4.9 1.i 1.3 4.2 1 "
            + "1.3q 2 1.2l 2.2l 3.5 2.5 2.5 2.2 3.6 1.6 e.2";
        case "age:V2_0": return
            "13l.g 1.c k 1tn.1z 1.w 7.q 4.5 1 1.k 3.6 1 2xt en ris.8mb 1mje.1 1eke.1 1eke.1 1eke.1 1eke.1 1eke.1 "
            + "1eke.1 1eke.1 1eke.1 1eke.1 1eke.1 1eke.1 1eke.1 1eke.2t4x";
        case "age:V2_1": return
            "6gc 183z";
        case "age:V3_0": return
            "dy.3 u.7 2.h 39.4 1d a.4 2f.8 j 38 3 1 1 1 u c 1u c 16.1 2.3 2k.1 4c 5k.2 2q.1 5 f 16.4 1.d 1.t 3.q "
            + "1h.1c 15d.1 1.h 3.n 1.8 1 2.6 3 4.5 1 1.7 i.2 ad 17 n.2 7 1.2 1.e 2 1c.x 1.4 1.1 1.6 3.3 6.p bq.6 1."
            + "1q 1 1.3 2.6 1 1.3 2.12 1 1.3 2.u 1 1.3 2.6 1 1.3 2.6 1.6 1.m 1.u 1 1.3 2.6 1.12 1.i 6.r z.2c c.hh 9"
            + ".s 3.28 3z.2k 3.9 m.e 1.9 6.2f 8.15 1hh o.5 2n.2 1e.1 2d.1 20 2v.8 7h 3d 1.t 3u.1 cp.7 x 2e.1 b2.73 "
            + "134.p 1.2g c.5x q.b 1o.2 3 9t.n g8.52t g96.wc 3.h 2.f 1.b 1.2 1 h1y yj.2";
        case "age:V3_1": return
            "s4.1 1dcq.v 100.u 1.3 c.q 51.11 2.11 148i.6t a.12 3.4z f6.2c 1.1y 1.1 2 2.1 2.3 1.b 1 1.3 1.1 1.1s 1"
            + ".3 2.7 1.6 1.r 1.3 1.4 1 3.6 1.9d 4.81 4.1d 7wg.wye g15.f1 fher u.2n";
        case "age:V3_2": return
            "f4 8e j.c 2w.1 s 43.1 1l.1 2.1 2.1 1d.f 9q.1 8x 1tx.1 16v.c 1.6 b.m 9.j c.c 1.2 1.1 1qr 6.4 4 7.4 d "
            + "1q.1 1e.6 2a.e 4o.b 6q.d 3g u.1f 7w.j 47.9 2g.7 m.1 2i.b 2.9 66.d 2i.r 4.f 74.e7 117.2 2f.1 8.1 2m 6"
            + "o.f 29.e 29.e mhu.1 g c 3 gve.1m pd 3.f 1h.1 18 6j.1";
        case "age:V4_0": return
            "f5 i.2 3b.1 1r.g 28.7 5.2 47.4 ec.3 9.8 1s.2 45.1 f 19.2 t.2 c4 54 1v 1 3s 2c.2 d 1v 1n 3l.7 5d.1 27"
            + "3 i.9 7a.s 3.b 4.b 4 3.15 2.4 2z.v lc.2z kn.1 6e ib.1 8e 7o.1 38.7 e.1 v2.d 1e7.1 1d 17.1 26.3 4n.3 "
            + "2r.1 v 534.1r yrh 21.1 c7.b 1.p 1.i 1.1 1.e 2.d y.3e 5.2 4.18 3.8 g0.t 1 3q.1 12.27 2.9 nq.5 2 1.17 "
            + "1.1 3 2 141s.2e a2 h3jy.6n";
        case "age:V4_1": return
            "fr.a 7q.4 4f.3 6u.1 4q y.2 1v i 1m.5 6p.t en 28 dj 1b rt.1 87.1 1 7e 1r 1r 13 v v v f 13 n.1 v.p 15y"
            + ".15 6.p 6.9 4.1 w.r 2.1 ng.2f i9.1 1.6 1d.4 t.3 1h 28 f hw.a fw 2t.1 i.a 5.f 7i.6 nb.5 6k.1a 1.1a x."
            + "2y e.18 a.1h 9 g.m 9.6 1.6 1.6 1.6 1.6 1.6 1.6 1.6 x.n 4.1 pu.f 4u lk7.l 1fo.m 6h.17 g90.2x mu.9 me."
            + "22 et.z 4.d 17u.3 1.1 5.7 1.2 1.q 4.2 4.8 8.8 13fr.1x v2.1";
        case "age:V5_0": return
            "g2.d 8b.2 9d 16.5 g.3 4m ed.1m ao.1 1.1 o2.1 d.1 2rx.23 4.18 g7.6 1f.1 ks.3 2l.1 1h gn.b ju 7o.3 nd."
            + "6 5.3 8s.c 7.3 o7z.3 5.1 7y.1j j2g.p 5 4io.oe 41.2q d.3 yjw.h uw.1";
        case "age:V5_1": return
            "og.3 2.1 2f 53 3w.f 6a.4 b.4 w.4 8e.h dt.1 66 z 5q t.1 30 30 q.1 8.1 k.7 59 6 t.1 c.5 3.6 dn.1 2p 3."
            + "2 25 5 2 7.2 4.5 q.1r 4.1 1l6 k5.16 3.b 1y.1j 3.e 3.1e 97.r 51.3 2i.5 9w 3v 2m 1h.3 104 l.9 3.3 7c v"
            + ".3 mj.4 4.14 3.4 7s.2 1.2 4.5 9u.v o.3 2.i l8 4i.j lp4.7 118.8b k.v 2.h 8.r 3n.4 2.2y 32.4 3k.1w 9.b"
            + " 12.2b b 4g.1i 9.d 2.9 2.3 gjo.2 o9.b 1g.19 3m.s 3.1c 18v.p 5 13hl 63a.17 4.2r";
        case "age:V5_2": return
            "10k.1 ka.19 2.e 5d 25 6 z.1 3k 15l.3 5d.3 58.4 1w.4 2a.5 e8 hi.8 fk.1x 50.1 1a 1x.1q 1.s 2.a 6.9 6.d"
            + " f6.y 7e jc.2 47.2 1i gu j9.1 t.2 4.9 1.i 1 4.n 2f sd.4 7q d.1 2z.6 8v sy.b lmc.7 zo.1b bk.2f 8o.9 4"
            + "m.r 2s.s 3.25 1.a 4.1 3k.r 4.1u o.4 68.19 2.9 8mu.m 4.1c 6sv.2 2qa.l 1.8 56.1 90.v 3k.1h 3.s 2.q 5.7"
            + " 3k.20 ev.u e9.1t 666.tq 11ap.a 5.u 2 b 1 2 3 3.4 8 7 p 1.1 2 a.3 2 33 f.x e.8 zp3.378";
        case "age:V6_0": return
            "10m.1 6w 1q dc.r 2 63.1 j 6.1 r.4 e2.5 c1 g j fx.3 21.1 oy.1 1nl.1f 8.3 e4 ig.7 s mn.a ka j 1.3 t 4."
            + "1 s z 1 4.2 9.1 1g.2 o e e.1 140 e u0.2 n1h.1 8b.1 1.1 e.9 28 li.5 2.5 2.5 9.6 1.6 fwj.f 3zy.25 4.t "
            + "hao.fs ds7.1 cri.e 2.d 2.e 1.e 28 1.a 1 1.1 1.2 1.2 5.7 1.6 1.9 6.8 1 2.1 1.9 4.1 1.9 23.p 1.1 1b.8 "
            + "l.1 4u.w f.5 1.1x 3.j c.10 1.4 l.g f.1q 1 1.51 1.3 3.1p i.n 43.4 1.f 1.2 1 1 1 1.2 1.5 2.3 1 2.3 1.b"
            + " 4.a 1c.1x 1m.37 11vw.65";
        case "age:V6_1": return
            "13j 38 ij 1.a 1j.q dt rx.1 dj 5 1b.2 23v.2 c.5 74.7 17.3 250 1 10k.1 1f 5 1k.1 5m.9 mfk 1bb.7 z 6q.1"
            + " m 25.1 km.m fnb.1 30w.1j 6.1 1e8.o 7.9 6.1g 1.d 1o.20 7.9 x2.1j 8.9 hfa.1w b.1a g.g oyo.3 1.q 1.1 1"
            + " 2 1.9 1.3 1 1 6 4 1 1 1.2 1.1 1 2 1 1 1 1 1.1 1 2.3 1.6 1.3 1.3 1 1.9 1.g 5.2 1.4 1.g 1g.1 hk.1 r8."
            + "3 58 g 3 1 1 1 3 6.1 4 1.1 4";
        case "age:V6_2": return
            "6gq";
        case "age:V6_3": return
            "17g 56x.3";
        case "age:V7_0": return
            "ov bs.7 2l.1 3a ij b.5 24 3c 7 hr 1f 24 3j 6c.9 1s1.7 f8.1 b5.e ft.1 6l.e jp.2 mu.6 lh uk.2 a.p 2.v "
            + "2.x 3.b 1.7 h6.6 nrp.5 6u.b b.2 2.1 1x dk.u 3h.3 4w.1b 4.1 gch.6 nx.1 j 8v.r z 1c.16 at.13 8.1f b 40"
            + ".8m 9.l a.7 6w.1q 8.8 cw.v w.12 4.b 3t.h 7.3 c.6 y7 5s.12 2e c 6.j b.h 1.16 36.1m 5.9 7.2 1.7 2.1 2."
            + "l 1.6 1.1 1.4 2.8 2.1 2.2 9 5.6 2.6 3.4 7f.1z 8.9 4m.1h 2.h 1i.1w b.9 g6.2a c cg.1k 1o6.15 5m.b 5 ds"
            + "b.u 1.9 4.1 2o.t 2.5 a.1x a.9 1.6 1.k 5.i fw0.2y 5.c 3.8 7.9 2.7 8kc.5g 2.f 1k8 w.l l.1 es.b 9 1y m."
            + "b 11 5.3 5.b h.6 1z 1 52 4.1 1r.1 4.6 t.h 1.14 1.2d 1y.1 d.1b 1y.9 g.c 3.3 3w.2c 17.b 4.1j 8.9 6.13 "
            + "8.t";
        case "age:V8_0": return
            "1pv.1 1a et 9s 78 1at 2.5 2io 5n.1 21s.3 mvx.8 1c8 6o y.5 90.1 gy.3 c.27 ga6.1 240.i 1.1 5.4 58.1 2."
            + "f 2.19 hs.1e d.1e 7.5 y1.3 e.4 4g.6 1 1.3 1.e 1.a 2e 27 hl.j 82.p 3.e 4.f 2ft 6e.5f 62k.g6 rkn.a 17b"
            + ".i3 f.4 1.e 4u5.2 26.1 27.4 10.7 73 23.4 6r.1 3v fz.8 2v.4 1n 11lr.4g1";
        case "age:V9_0": return
            "1py.7 m.e pp 5q 4.2 1.6 n.2 2yv.8 aa 16n.3 210.1 nzd 7q hjb.1 m9.z 4.z 2ma ch.2h 1 1 ea.c 13n.8 1.18"
            + " 1.d a.s 3.v 2.l 1.d gfd v.4q4 j.ky gst.6 1.g 2.6 1.1 1.4 1qt.22 5.9 4.1 1mj.h 3y n2 15 8c.1 x.2 f6."
            + "5 1.7 8 2.b 1.b 4.e 12.c";
        case "age:V10_0": return
            "1nk.a b5.1 70.5 e8 1m.1 33u 72.3 jp n3 1jm he.4 kk luv.k jlu.2 4i8.1z 8.1f 2.m 1.4 gt.6 1.1 1.17 3 1"
            + ".1 1.8 8.9 gav co0.7w 29.az cis.5 vh.1 y.1 ef.b j 8.7 1.1 p i.c 12.5 1k.m 1615.5rk";
        case "age:V11_0": return
            "128 13 2u el.2 5v 8a 3b b1 3j 2cz t3.16 2.2 2yi.2 m.o 4.e gb.4 kg lvf.4 1j3 8.1 90.1 j78.1 i jb.13 8"
            + ".9 cm.13 8.15 ab 3a.2 dw 82 jf 6d.1n gx jm.5 1.1 1.10 1.1 1.5 7.9 8m.o fnr.2i 502.4 esu.j 3i.6 4xk.1"
            + "v vu 155 63.3 ac.2 s.4 2.3 3 1.3 o.a d.9 7.1 10.o 2o.d";
        case "age:V12_0": return
            "2gn em 2 2 1.5 4 7 7.1 2 d 2tb 2xa 1h gf nze.5 2.4 pr.1 jug.m vc go kn.7 2.19 2.a 4f.1 116.1d d 3zk."
            + "8 bnw.5 4 1b.8 2i.1 4r2.5 860.2 h.3 9eg.18 3.d 2.9 4.1 a8.1l 5 18r qd.1o tq 12g 10 6d.b 81.2 1b 1d 9"
            + " 15.5 3.1 a.5 3.7 2.2 1c.2b s.3 4.2 5.2 d.5";
        case "age:V12_1": return
            "a2n";
        case "age:V13_0": return
            "1q6.9 i5 by 3g 2m5.1 3bq jc.2 o8.4 5iu.9 g8g.c 1je.3 16.1 1h mz.3 h0w 2jn.15 1.2 2.1 72.r aj 3q.1 i2"
            + " 5.1 wu.6 2 2.7 1.1 1.t 1.1 2.b 9.9 192 fub b.1 5c1.de 16.8 jr8.2 2l.2 1p 10o.1 z.1 c3.1 2i 2t 4.1 1"
            + "6.1 6.2 t 4o e.3 f.i 7.6 9.2 d.6 15.42 1.1i 11.9 xr1.6 hlu.3t6";
        case "age:V14_0": return
            "17h gi.u 1.1 6.7 l i.a o9 w 3j 20f 7 9 6n j5.d 3h 1c.1 hn jp 29a 1b dv.a mfz.2 1j4.1 e.1 1 1.4 o.2 g"
            + "jx al.f 3j 1a.1 1gw.a 1.e 1.6 1.1 1.a 1.e 1.6 1.1 cj.5 1.15 1.8 1it.p 6e.5 24 16e 3q.6 o9.f 440.2q b"
            + "jx.26 1.9 dnq.3 1.6 1.1 80.3 5wd.19 2.m 9.37 f9.1 2l1.u oh.u 10x.6 1.3 1.1 1.e 2xq.2 7k aw 2a 4u.1 1"
            + "8.3 a.3 8.2 h.2 6.7 8.6 xyf.1 385.3";
        case "age:V15_0": return
            "2k3 d6 1elq.2 n3.2 1q6.9 s6.g 1.14 3.r 445 9.s onw y 6lm.j 2fl.5 79.1p x u8.15 3j6 47.2 4.4 2h ij.2 "
            + "f.1 10.2 b.2 1 e.1 a.1 c e.1 116o i6u.38f";
        case "age:V15_1": return
            "9h8.3 dr 3tvk.h9";
        case "age:V16_0": return
            "1p3 3p2.1 1b 7d.1 1i4.2 2pm.1 nad.2 c.2 ijn.1f 1fw.11 3.s 8.1 8i.2 1j w3.9 1 2 1.11 1.9 1 2 1.3 1.9 "
            + "1.1 8.1 kt.j yk.x e.9 o0 45h.32y 5qd.1l 2di.1l 685 cg0.6x 6.c3 4kc.16 4 3oy.9 4.1 cn 5 1a 7 l 2 9 69"
            + ".10";
        default: return null;
        }
    }
}
