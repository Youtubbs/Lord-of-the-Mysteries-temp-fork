package net.swimmingtuna.lotm.beyonder.api;

import net.swimmingtuna.lotm.beyonder.*;

public enum BeyonderPathway {
    APOTHECARY,
    APPRENTICE,
    ARBITER,
    ASSASSIN,
    BARD,
    CORPSE_COLLECTOR,
    CRIMINAL,
    HUNTER,
    LAWYER,
    MARAUDER,
    MONSTER,
    MYSTERY_PRYER,
    PLANTER,
    PRISONER,
    READER,
    SAILOR,
    SAVANT,
    SECRETS_SUPPLICANT,
    SEER,
    SLEEPLESS,
    SPECTATOR,
    WARRIOR;

    public BeyonderClass getPathway(){
        switch (this){
            case APOTHECARY -> {return new ApothecaryClass();}
            case APPRENTICE -> {return new ApprenticeClass();}
            case ARBITER -> {return new ArbiterClass();}
            case ASSASSIN -> {return new AssassinClass();}
            case BARD -> {return new BardClass();}
            case CORPSE_COLLECTOR -> {return new CorpseCollectorClass();}
            case CRIMINAL -> {return new CriminalClass();}
            case HUNTER -> {return new HunterClass();}
            case LAWYER -> {return new LawyerClass();}
            case MARAUDER -> {return new MarauderClass();}
            case MONSTER -> {return new MonsterClass();}
            case MYSTERY_PRYER -> {return new MysteryPryerClass();}
            case PLANTER -> {return new PlanterClass();}
            case PRISONER -> {return new PrisonerClass();}
            case READER -> {return new ReaderClass();}
            case SAILOR -> {return new SailorClass();}
            case SAVANT -> {return new SavantClass();}
            case SECRETS_SUPPLICANT -> {return new SecretsSupplicantClass();}
            case SEER -> {return new SeerClass();}
            case SLEEPLESS -> {return new SleeplessClass();}
            case SPECTATOR -> {return new SpectatorClass();}
            case WARRIOR -> {return new WarriorClass();}
            default -> {return new ApprenticeClass();}
        }
    }
}
