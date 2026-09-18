import { useState } from 'react';
import { Icon } from '../../components/Icon';

type Item = { title: string; content: string };

export function ProductAccordions({ description }: { description: string | null }) {
  const items: Item[] = [
    { title: 'Descrição & detalhes', content: description || 'Modelagem criada para acompanhar seus movimentos com conforto, sustentação e acabamento preciso.' },
    { title: 'Composição & tecnologia', content: 'Tecido tecnológico de alta elasticidade, toque macio e secagem rápida. A composição específica consta na etiqueta interna da peça.' },
    { title: 'Cuidados com a peça', content: 'Lave em ciclo delicado com água fria, não use alvejante e seque à sombra para preservar a elasticidade e a cor.' },
    { title: 'Trocas & devoluções', content: 'Primeira troca gratuita em até 30 dias após o recebimento, conforme as condições da loja.' },
  ];
  const [open, setOpen] = useState<string | null>('Descrição & detalhes');
  return <div className="sf-product-accordions">{items.map((item) => {
    const expanded = open === item.title;
    return <section key={item.title}><button type="button" aria-expanded={expanded} onClick={() => setOpen(expanded ? null : item.title)}><span>{item.title}</span><Icon>{expanded ? 'remove' : 'add'}</Icon></button>{expanded && <p>{item.content}</p>}</section>;
  })}</div>;
}
