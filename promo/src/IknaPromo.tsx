import React from "react";
import { AbsoluteFill, Sequence } from "remotion";
import { AudioTrack } from "./audio/SfxTrack";
import { FontStyles, TOKENS } from "./components/Look";
import {
  SceneCatalogueV4,
  SceneFlowAndDone,
  SceneIntroAndStudy,
  SceneOutroV4,
  ScenePillarsV4,
  SceneProfileV4,
  SceneThemesV4,
} from "./scenes/PromoScenes";
import { SHOTS } from "./timeline";

export type IknaPromoProps = {
  bgm: boolean;
};

export const IknaPromo: React.FC<IknaPromoProps> = ({ bgm }) => {
  return (
    <AbsoluteFill style={{ backgroundColor: TOKENS.bg }}>
      <FontStyles />
      <AudioTrack bgm={bgm} />

      <Sequence
        from={SHOTS.s1_intro_study.from}
        durationInFrames={SHOTS.s1_intro_study.to - SHOTS.s1_intro_study.from}
        name="Act1_Intro_Study"
      >
        <SceneIntroAndStudy />
      </Sequence>

      <Sequence
        from={SHOTS.s2_flow_done.from}
        durationInFrames={SHOTS.s2_flow_done.to - SHOTS.s2_flow_done.from}
        name="Act2_Flow_Done"
      >
        <SceneFlowAndDone />
      </Sequence>

      <Sequence
        from={SHOTS.s3_themes.from}
        durationInFrames={SHOTS.s3_themes.to - SHOTS.s3_themes.from}
        name="Act3_Themes"
      >
        <SceneThemesV4 />
      </Sequence>

      <Sequence
        from={SHOTS.s4_catalogue.from}
        durationInFrames={SHOTS.s4_catalogue.to - SHOTS.s4_catalogue.from}
        name="Act4_Catalogue"
      >
        <SceneCatalogueV4 />
      </Sequence>

      <Sequence
        from={SHOTS.s5_profile.from}
        durationInFrames={SHOTS.s5_profile.to - SHOTS.s5_profile.from}
        name="Act5_Profile_Analytics"
      >
        <SceneProfileV4 />
      </Sequence>

      <Sequence
        from={SHOTS.s6_pillars.from}
        durationInFrames={SHOTS.s6_pillars.to - SHOTS.s6_pillars.from}
        name="Act6_Kinetic_Pillars"
      >
        <ScenePillarsV4 />
      </Sequence>

      <Sequence
        from={SHOTS.s7_outro.from}
        durationInFrames={SHOTS.s7_outro.to - SHOTS.s7_outro.from}
        name="Act7_Grand_Finale"
      >
        <SceneOutroV4 />
      </Sequence>
    </AbsoluteFill>
  );
};
