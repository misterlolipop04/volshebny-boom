package ru.daniel.boom;

import org.junit.jupiter.api.Test;
import ru.daniel.boom.model.*;
import ru.daniel.boom.service.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class GameEngineTests {
    private final GameEngine engine = new GameEngine(new RandomCharacterAssigner(),new Random(11));
    private final List<GameCharacter> characters = List.of(new GameCharacter("mage","Волшебница","#aaa"),new GameCharacter("bard","Бард","#aaa"),new GameCharacter("cat","Котофея","#aaa"));
    private GameState start() {return engine.create(List.of("А","Б","В"),characters,0);}
    private GameAction action(String type,Integer seat,Integer amount) {return new GameAction(type,seat,amount,null,null);}
    @Test void createsUniqueCharactersWithTwentyHealth() {
        var g=start(); assertEquals(3,g.players().stream().map(p->p.character().id()).distinct().count());
        assertTrue(g.players().stream().allMatch(p->p.health()==20)); assertEquals(1,g.fate());
    }
    @Test void createsPartyWithManualAndRandomCharacters() {
        var g=engine.create(List.of("А","Б","В"),characters,1,Arrays.asList("bard",null,"mage"));
        assertEquals(List.of("bard","cat","mage"),g.players().stream().map(p->p.character().id()).toList());
        assertEquals(0,g.players().getFirst().notes());
        assertEquals(1,g.currentSeat());
        assertThrows(IllegalArgumentException.class,()->engine.create(List.of("А","Б","В"),characters,0,Arrays.asList("bard","bard",null)));
    }
    @Test void drawFourAdvancesFateOnlyOnce() {
        var r=engine.apply(start(),action("DRAW",0,4)); assertEquals(16,r.game().players().getFirst().health()); assertEquals(2,r.game().fate());
    }
    @Test void fateWrapsFromThree() {
        var g=engine.apply(start(),action("SET_FATE",null,3)).game(); var r=engine.apply(g,action("DRAW",0,1));
        assertTrue(r.fateTriggered()); assertEquals(1,r.game().fate());
    }
    @Test void fateDrawWithNoDamageDoesNotAdvance() {
        var r=engine.apply(start(),new GameAction("DRAW",0,3,0,"FATE")); assertEquals(20,r.game().players().getFirst().health());assertEquals(1,r.game().fate());
    }
    @Test void boomChangesLivingHealthButNotFate() {
        var g=engine.apply(start(),action("HEALTH",0,-5)).game(); var r=engine.apply(g,action("BOOM",0,null));
        assertEquals(List.of(16,18,18),r.game().players().stream().map(Player::health).toList());assertEquals(1,r.game().fate());
    }
    @Test void skipsDeadPlayersAndCanReverse() {
        var g=engine.apply(start(),action("HEALTH",1,-30)).game();assertEquals(0,g.players().get(1).health());
        g=engine.apply(g,action("NEXT",null,null)).game();assertEquals(2,g.currentSeat());
        g=engine.apply(g,action("REVERSE",null,null)).game();g=engine.apply(g,action("NEXT",null,null)).game();assertEquals(0,g.currentSeat());
    }
    @Test void winnerAndReopen() {
        var g=engine.apply(start(),action("HEALTH",1,-20)).game();g=engine.apply(g,action("HEALTH",2,-20)).game();assertEquals(0,g.winnerSeat());
        g=engine.apply(g,action("FINISH",null,null)).game();assertTrue(g.finished());
        g=engine.apply(g,action("REOPEN",null,null)).game();g=engine.apply(g,action("HEALTH",1,2)).game();assertNull(g.winnerSeat());
    }
    @Test void equalHealthChoosesClosestRight() {assertEquals(2,GameEngine.extremeHealth(start().players(),1,true).orElseThrow().seat());}
    @Test void rejectsInvalidPlayerCountAndDraw() {assertThrows(IllegalArgumentException.class,()->engine.create(List.of("А","Б"),characters,null));assertThrows(IllegalArgumentException.class,()->engine.apply(start(),action("DRAW",0,0)));}
    @Test void resourcesCanBeSetFromPhysicalCard() {var g=start();var bard=g.players().stream().filter(p->p.character().id().equals("bard")).findFirst().orElseThrow();g=engine.apply(g,action("NOTES",bard.seat(),8)).game();assertEquals(8,g.players().get(bard.seat()).notes());}
    @Test void bardNotesDeltasAreBounded() {
        var g=start();
        int seat=g.players().stream().filter(p->p.character().id().equals("bard")).findFirst().orElseThrow().seat();
        assertEquals(0,g.players().get(seat).notes());
        g=engine.apply(g,action("NOTES",seat,8)).game();
        g=engine.apply(g,action("NOTES_DELTA",seat,-5)).game();
        assertEquals(3,g.players().get(seat).notes());
        g=engine.apply(g,action("NOTES_DELTA",seat,-8)).game();
        assertEquals(0,g.players().get(seat).notes());
        g=engine.apply(g,action("NOTES_DELTA",seat,-1)).game();
        assertEquals(0,g.players().get(seat).notes());
        g=engine.apply(g,action("NOTES_DELTA",seat,1)).game();
        assertEquals(1,g.players().get(seat).notes());
        g=engine.apply(g,action("NOTES",seat,8)).game();
        g=engine.apply(g,action("NOTES_DELTA",seat,1)).game();
        assertEquals(8,g.players().get(seat).notes());
        var state=g;
        int other=state.players().stream().filter(p->p.seat()!=seat).findFirst().orElseThrow().seat();
        assertThrows(IllegalArgumentException.class,()->engine.apply(state,action("NOTES_DELTA",other,1)));
    }
    @Test void healthCannotExceedTwenty() {
        var g=engine.apply(start(),action("HEALTH",0,100)).game();
        assertEquals(20,g.players().getFirst().health());
        g=engine.apply(g,action("HEALTH",0,-1)).game();
        g=engine.apply(g,action("HEALTH",0,5)).game();
        assertEquals(20,g.players().getFirst().health());
    }
    @Test void boomAllowsCustomDamageAndHealing() {
        var g=engine.apply(start(),action("HEALTH",0,-5)).game();
        var r=engine.apply(g,new GameAction("BOOM",0,3,4,null));
        assertEquals(List.of(18,16,16),r.game().players().stream().map(Player::health).toList());
        assertEquals(1,r.game().fate());
        assertTrue(r.notice().contains("7 карт из стопки без урона"));
    }
    private GameState roninGame(int... health) {
        var players=new ArrayList<Player>();
        for(int i=0;i<health.length;i++) players.add(new Player(i,"Игрок "+i,
            i==1?new GameCharacter("ronin","Ронин","#fff"):new GameCharacter("other"+i,"Другой","#aaa"),health[i],null));
        return new GameState("test","","",3,1,-1,false,players);
    }
    @Test void roninChoosesClosestRightEvenWhenDirectionIsReversed() {
        var r=engine.apply(roninGame(18,20,18,18),action("BOOM",1,null));
        assertEquals(List.of(18,20,13,18),r.game().players().stream().map(Player::health).toList());
        assertEquals(3,r.game().fate());
    }
    @Test void roninChoosesHighestLivingOpponentAcrossWrap() {
        var r=engine.apply(roninGame(17,10,0,12),new GameAction("BOOM",1,2,5,null));
        assertEquals(List.of(12,12,0,12),r.game().players().stream().map(Player::health).toList());
    }
    @Test void roninAllowsCustomReductionAndHealing() {
        var r=engine.apply(roninGame(17,10,0,12),new GameAction("BOOM",1,0,7,null));
        assertEquals(List.of(10,10,0,12),r.game().players().stream().map(Player::health).toList());
        assertEquals(3,r.game().fate());
        assertTrue(r.notice().contains("4 карты из стопки без урона"));
        assertFalse(r.notice().contains("карту судьбы"));
    }
    @Test void roninAllowsZeroReductionAndRejectsInvalidValues() {
        var g=roninGame(17,19,0,12);
        var r=engine.apply(g,new GameAction("BOOM",1,5,0,null));
        assertEquals(List.of(17,20,0,12),r.game().players().stream().map(Player::health).toList());
        assertThrows(IllegalArgumentException.class,()->engine.apply(g,new GameAction("BOOM",1,1,-1,null)));
        assertThrows(IllegalArgumentException.class,()->engine.apply(g,new GameAction("BOOM",1,1,21,null)));
    }
    @Test void fateButtonWrapsAndNotifies() {
        var g=engine.apply(start(),action("SET_FATE",null,3)).game();
        var r=engine.apply(g,action("FATE",null,null));assertTrue(r.fateTriggered());assertEquals(1,r.game().fate());
    }
}
