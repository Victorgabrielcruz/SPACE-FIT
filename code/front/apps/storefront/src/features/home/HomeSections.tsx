import type { PublicProductResponse, StorefrontSectionResponse } from '@space-fit/contracts';

import { Reveal } from '../../components/common/Reveal';
import { Benefits } from './Benefits';
import { Categories } from './Categories';
import { Favorites } from './Favorites';
import { Hero } from './Hero';
import { Manifesto } from './Manifesto';
import { Musas } from './Musas';
import { NewArrivals } from './NewArrivals';
import { Newsletter } from './Newsletter';
import { Social } from './Social';

function HomeSection({ section }: { section: StorefrontSectionResponse }) {
  switch (section.type) {
    case 'HERO':
      return <Hero hero={section.payload.hero} />;
    case 'FEATURED_CATEGORIES':
      return <Categories title={section.title} categories={section.payload.categories} />;
    case 'NEW_ARRIVALS':
      return <NewArrivals value={section.payload.newArrivals} />;
    case 'MUSA_FIT':
      return <Musas title={section.title} features={section.payload.features} />;
  }
}

type HomeSectionsProps = {
  sections: StorefrontSectionResponse[];
  featuredProducts: PublicProductResponse[];
  socialImages: string[];
};

export function HomeSections({ sections, featuredProducts, socialImages }: HomeSectionsProps) {
  const hasArrivals = sections.some((section) => section.type === 'NEW_ARRIVALS');
  const editorial = (
    <>
      <Reveal>
        <Manifesto />
      </Reveal>
      <Reveal>
        <Favorites products={featuredProducts} />
      </Reveal>
    </>
  );

  return (
    <>
      {sections.map((section) => (
        <div className="sf-section-slot" key={section.type}>
          {section.type === 'HERO' ? (
            <HomeSection section={section} />
          ) : (
            <Reveal>
              <HomeSection section={section} />
            </Reveal>
          )}
          {section.type === 'NEW_ARRIVALS' && editorial}
        </div>
      ))}
      {!hasArrivals && editorial}
      <Reveal>
        <Social images={socialImages} />
      </Reveal>
      <Reveal>
        <Benefits />
      </Reveal>
      <Reveal>
        <Newsletter />
      </Reveal>
    </>
  );
}
