package com.shatteredpixel.shatteredpixeldungeon.labyrinth;

//Pure rules for the dying barbarian: he gives his gift and speaks once, then dies and stays as a body.
//"given" is the saved state; once given he is a body.
public class DyingBarbarianRules {

	public enum Reply { LAST_WORDS, BODY }

	public static Reply reply( boolean given ) {
		return given ? Reply.BODY : Reply.LAST_WORDS;
	}

	public static boolean givesPotion( boolean given ) {
		return !given;
	}

	public static boolean diesAfter( boolean given ) {
		return !given;
	}
}
