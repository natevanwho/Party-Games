import { shuffleArray } from "./just-one-rules.js";

export const MIN_ACT_YOUR_AGE_PLAYERS = 3;
export const ACT_YOUR_AGE_HAND_SIZE = 5;
export const MIN_ACT_YOUR_AGE = 1;
export const MAX_ACT_YOUR_AGE = 100;

export function ageBracketLabelAndTip(age) {
  if (age <= 4) {
    return [`Toddler / Preschool (${age})`, "Short simple sentences, big curiosity, naps, and favorite snacks."];
  }
  if (age <= 9) {
    return [`Elementary Kid (${age})`, "Recess games, cartoons, losing teeth, and big enthusiasm."];
  }
  if (age <= 13) {
    return [`Pre-Teen (${age})`, "Growing independence, weekend hobbies, friends, and favorite shows."];
  }
  if (age <= 18) {
    return [`Teenager (${age})`, "High school life, learning to drive, late nights, and hanging out."];
  }
  if (age <= 25) {
    return [`Young Adult (${age})`, "First apartment energy, takeout, staying out late, figuring life out."];
  }
  if (age <= 39) {
    return [`Thirties Vibe (${age})`, "Busy schedules, strong coffee opinions, errands, and hosting friends."];
  }
  if (age <= 59) {
    return [`Mid-Life Pro (${age})`, "Classic music nostalgia, practical advice, comfort routines, and travel."];
  }
  if (age <= 79) {
    return [`Golden Years (${age})`, "Unrushed mornings, lifetime stories, favorite hobbies, and early dinners."];
  }
  return [`Legend Status (${age})`, "Decades of perspective, sharp wit, zero rush, and bold honesty."];
}

export function buildShuffledAgeDeck(randomFn = Math.random) {
  const ages = Array.from({ length: MAX_ACT_YOUR_AGE - MIN_ACT_YOUR_AGE + 1 }, (_, i) => i + MIN_ACT_YOUR_AGE);
  return shuffleArray(ages, randomFn);
}

export function playCardAndDrawReplacement(currentHand, playedCardId, drawPile, discardPile, randomFn = Math.random) {
  const playedCard = currentHand.find((c) => c.id === playedCardId);
  if (!playedCard) {
    return {
      updatedHand: currentHand,
      updatedDrawPile: drawPile,
      updatedDiscardPile: discardPile,
      drawnReplacementCard: null
    };
  }

  const keptCards = currentHand.filter((c) => c.id !== playedCardId);
  let nextDraw = [...drawPile];
  let nextDiscard = [...discardPile, playedCard];

  if (nextDraw.length === 0 && nextDiscard.length > 0) {
    const recyclable = discardPile.length > 0 ? discardPile : nextDiscard;
    nextDraw = shuffleArray(recyclable, randomFn);
    nextDiscard = discardPile.length > 0 ? [playedCard] : [];
  }

  const replacement = nextDraw[0] ?? null;
  const remainingDraw = replacement ? nextDraw.slice(1) : [];
  const updatedHand = replacement ? [...keptCards, replacement] : keptCards;

  return {
    updatedHand,
    updatedDrawPile: remainingDraw,
    updatedDiscardPile: nextDiscard,
    drawnReplacementCard: replacement
  };
}

export function getOrderedActYourAgeGuessers(players, actorIndex) {
  if (!Array.isArray(players) || players.length <= 1) return [];
  const safeActorIdx = ((Number(actorIndex) || 0) % players.length + players.length) % players.length;
  const ordered = [];
  for (let offset = 1; offset < players.length; offset++) {
    ordered.push(players[(safeActorIdx + offset) % players.length]);
  }
  return ordered;
}

export function scoreActYourAgeTurn({ turnNumber, rotationNumber, actor, secretAge, guessers, guesses, askedQuestions }) {
  const distances = guessers
    .map((player) => {
      const guessed = guesses[player.id];
      if (!Number.isInteger(guessed)) return null;
      return { player, guessedAge: guessed, distance: Math.abs(guessed - secretAge) };
    })
    .filter(Boolean);

  const minDistance = distances.length ? Math.min(...distances.map((d) => d.distance)) : Infinity;
  const closestPlayerIds = distances.filter((d) => d.distance === minDistance).map((d) => d.player.id);
  const closestSet = new Set(closestPlayerIds);
  const exactMatchCount = distances.filter((d) => d.distance === 0).length;
  const exactMatchAwardedToActor = exactMatchCount > 0;
  const actorMissedPenalty = distances.length > 0 && minDistance > 10;
  const actorPointsDelta = exactMatchCount > 0 ? exactMatchCount : actorMissedPenalty ? -1 : 0;

  const guessOutcomes = distances
    .slice()
    .sort((a, b) => a.distance - b.distance || a.player.circleIndex - b.player.circleIndex)
    .map(({ player, guessedAge, distance }) => {
      const isClosestWinner = closestSet.has(player.id);
      const isExactHit = distance === 0;
      const pointsAwarded = isExactHit ? 2 : isClosestWinner ? 1 : 0;
      return {
        playerId: player.id,
        playerName: player.name,
        guessedAge,
        distance,
        isClosestWinner,
        isExactHit,
        pointsAwarded
      };
    });

  return {
    turnNumber,
    rotationNumber,
    actorId: actor.id,
    actorName: actor.name,
    secretAge,
    closestPlayerIds,
    minDistance,
    exactMatchCount,
    exactMatchAwardedToActor,
    actorMissedPenalty,
    actorPointsDelta,
    guessOutcomes,
    askedQuestions
  };
}
