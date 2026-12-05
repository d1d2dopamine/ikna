import React from "react";
import { Composition } from "remotion";
import { IknaPromo } from "./IknaPromo";
import { FPS, HEIGHT, TOTAL_FRAMES, WIDTH } from "./timeline";

export const RemotionRoot: React.FC = () => {
  return (
    <Composition
      id="IknaPromo"
      component={IknaPromo}
      durationInFrames={TOTAL_FRAMES}
      fps={FPS}
      width={WIDTH}
      height={HEIGHT}
      defaultProps={{ bgm: true }}
    />
  );
};
