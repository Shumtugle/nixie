/*
 * Which language a page is written in: by its letters where they give it
 * away, by its smallest words otherwise. What the page says of itself is a
 * hint and no more, for many a page was copied together with its claim.
 * Answers a two-letter code, or nothing when it cannot be told.
 */
(function (text, claim) {
  claim = (claim || '').toLowerCase().split(/[-_]/)[0];
  claim = {iw: 'he', nb: 'no', nn: 'no'}[claim] || claim;
  var small = text.toLowerCase();
  function many(re) {
    return (small.match(re) || []).length;
  }
  var all = many(/\p{L}/gu);
  if (all < 2) {
    return claim;
  }
  if (many(/[\u3040-\u30ff]/g) > all * 0.08) {
    return 'ja';
  }
  if (many(/[\uac00-\ud7af]/g) > all * 0.2) {
    return 'ko';
  }
  if (many(/[\u3400-\u9fff]/g) > all * 0.2) {
    return 'zh';
  }
  var other = {el: /[\u0370-\u03ff]/g, he: /[\u0590-\u05ff]/g, ar: /[\u0600-\u06ff]/g,
    hi: /[\u0900-\u097f]/g, th: /[\u0e00-\u0e7f]/g, ka: /[\u10a0-\u10ff]/g, hy: /[\u0530-\u058f]/g};
  for (var o in other) {
    if (many(other[o]) > all * 0.4) {
      return o === 'ar' && (claim === 'fa' || claim === 'ur') ? claim : o;
    }
  }
  if (many(/[\u0400-\u04ff]/g) > all * 0.4) {
    if (many(/[\u045e]/g) > all * 0.004) {
      return 'be';
    }
    if (many(/[\u0456\u0457\u0454\u0491]/g) > all * 0.01) {
      return 'uk';
    }
    if (many(/[\u0458\u0459\u045a\u045b\u045f]/g) > all * 0.01) {
      return claim === 'mk' ? 'mk' : 'sr';
    }
    if (many(/[\u044b\u044d\u0451]/g) > all * 0.005) {
      return 'ru';
    }
    return claim === 'bg' || claim === 'mk' ? claim : many(/\u044a/g) > all * 0.008 ? 'bg' : 'ru';
  }
  var words = {
    en: 'the of and to in is that for it was with as on are this by be from have not or which you an at we they their has but',
    de: 'der die und das ist nicht ein eine den mit von zu auf für im dem sich des auch es an werden aus er hat sie nach bei wird sind',
    es: 'el la de que y en los las un una es por con para se del no su al como más pero lo sus este ha está son muy',
    fr: 'le la les de des et en un une est que qui dans pour pas du au sur il plus par avec ce sont ne se cette aux mais vous nous',
    it: 'il di che la e un una per non è con del della sono in le si da dei al nel come più anche ha gli alla ma questo delle',
    pt: 'o a de que e do da em um uma para com não os as no na por mais dos das se foi ao é são como mas pelo você',
    nl: 'de het een van en in is dat op te niet zijn voor met die er aan ook als bij maar door naar om was hij wordt nog deze',
    pl: 'w i na z się do nie to że jest o jak po co dla od za przez są tym może tylko oraz jego był ale które już czy',
    tr: 've bir bu için ile da de olarak daha çok en gibi olan ne kadar sonra var değil ancak ya her olduğu o ama kendi ben',
    fi: 'ja on ei se että oli hän ovat mutta kun myös joka tai niin sen kuin ole hänen mukaan voi jo nyt vain mitä siitä jos tämä olla sekä ovat',
    et: 'ja on ei et see oli ta kui ka mis aga oma või ning selle välja seda nii siis veel pärast kes üle mitte saab',
    sv: 'och i att det som en på är av för med den till inte har de ett om var jag men sig från vi så kan när ska',
    no: 'og i det som en på er av for med til den ikke har de et om var jeg men seg fra vi så kan når skal å',
    da: 'og i at det som en på er af for med til den ikke har de et om var jeg men sig fra vi så kan når skal blev',
    cs: 'a se na je že v s z do o to jako by ale jsou pro byl jeho které který nebo podle jsem také po má už jen',
    ro: 'și de în a la cu pe o că nu din mai pentru este un care sunt au fost ce sau prin dar după se către',
    hu: 'a az és hogy nem is egy ez van volt meg csak de már mint még el azt ki ha vagy kell lesz szerint után'
  };
  var seen = {};
  var total = 0;
  (small.match(/[\p{L}]+/gu) || []).forEach(function (w) {
    seen[w] = (seen[w] || 0) + 1;
    total++;
  });
  var best = '';
  var top = 0;
  var marks = {};
  for (var l in words) {
    var sum = 0;
    words[l].split(' ').filter(function (w, i, list) { return list.indexOf(w) === i; })
      .forEach(function (w) { sum += seen[w] || 0; });
    marks[l] = sum;
    if (sum > top) {
      top = sum;
      best = l;
    }
  }
  /* Too few words to go by: the claim, if there is one. */
  if (top < 3 || top < total * 0.06) {
    return claim || (top >= 2 ? best : '');
  }
  return claim && marks[claim] >= top * 0.75 ? claim : best;
})
