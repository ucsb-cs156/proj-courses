import{a as e,n as t}from"./rolldown-runtime-DkW27tQK.js";import{t as n}from"./react-B6tGW3fj.js";import{t as r}from"./jsx-runtime-ATHzeHXA.js";import{n as i,t as a}from"./UserTypeahead-DtH6uXHh.js";import{n as o,t as s}from"./usersFixtures-6a0-5myW.js";var c,l,u,d,f,p,m,h,g,_,v,y,b,x,S,C;function w(){return(w=t((()=>{c=e(n()),i(),s(),l=r(),{expect:u,userEvent:d,within:f}=__STORYBOOK_MODULE_TEST__,p={title:`components/Users/UserTypeahead`,component:a},m=({allUsers:e=o.threeUsers,...t})=>{let[n,r]=(0,c.useState)([]),[i,s]=(0,c.useState)(null),u=t=>{let n=t.toLowerCase();r(e.filter(e=>e.fullName.toLowerCase().includes(n)||e.email.toLowerCase().includes(n)))};return(0,l.jsxs)(l.Fragment,{children:[(0,l.jsx)(a,{...t,suggestions:n,onInputChange:u,onSelect:s}),(0,l.jsxs)(`p`,{className:`mt-3`,children:[`Selected:`,` `,i?`${i.fullName} (${i.email})`:`none`]})]})},h=m.bind({}),h.args={},g=(e,t,n)=>({...o.threeUsers[0],id:e,fullName:t,email:n,admin:!1}),_=[g(11,`Charlie Tuna`,`ctuna@ucsb.edu`),g(12,`Chris Gaucho`,`cgaucho@ucsb.edu`),g(13,`Chris Taylor`,`ctaylor@ucsb.edu`),g(14,`Christopher Reeves`,`creeves@ucsb.edu`),g(15,`Christine Keener`,`ckeener@ucsb.edu`)],v=m.bind({}),v.args={allUsers:_},v.play=async({canvasElement:e})=>{let t=f(e);await d.type(t.getByRole(`combobox`),`Chris`);let n=await t.findAllByRole(`option`);await u(n).toHaveLength(4),await d.keyboard(`{ArrowDown}`),await u(n[0]).toHaveAttribute(`aria-selected`,`true`)},y=m.bind({}),y.args={allUsers:[]},b=e=>(0,l.jsx)(a,{...e,suggestions:[],isLoading:!0,onInputChange:()=>{},onSelect:()=>{}}),x=Array.from({length:15},(e,t)=>({...o.threeUsers[0],id:100+t,fullName:`Student Number${t}`,email:`student${t}@ucsb.edu`})),S=m.bind({}),S.args={allUsers:x,maxSuggestions:10},b.__docgenInfo={description:``,methods:[],displayName:`Loading`},C=[`Default`,`Try_Chris_Gaucho`,`NoMatches`,`Loading`,`TooManyMatches`],h.parameters={...h.parameters,docs:{...h.parameters?.docs,source:{originalSource:`({
  allUsers = usersFixtures.threeUsers,
  ...args
}) => {
  const [suggestions, setSuggestions] = useState([]);
  const [selected, setSelected] = useState(null);
  const handleInputChange = text => {
    const needle = text.toLowerCase();
    setSuggestions(allUsers.filter(u => u.fullName.toLowerCase().includes(needle) || u.email.toLowerCase().includes(needle)));
  };
  return <>
      <UserTypeahead {...args} suggestions={suggestions} onInputChange={handleInputChange} onSelect={setSelected} />
      <p className="mt-3">
        Selected:{" "}
        {selected ? \`\${selected.fullName} (\${selected.email})\` : "none"}
      </p>
    </>;
}`,...h.parameters?.docs?.source}}},v.parameters={...v.parameters,docs:{...v.parameters?.docs,source:{originalSource:`({
  allUsers = usersFixtures.threeUsers,
  ...args
}) => {
  const [suggestions, setSuggestions] = useState([]);
  const [selected, setSelected] = useState(null);
  const handleInputChange = text => {
    const needle = text.toLowerCase();
    setSuggestions(allUsers.filter(u => u.fullName.toLowerCase().includes(needle) || u.email.toLowerCase().includes(needle)));
  };
  return <>
      <UserTypeahead {...args} suggestions={suggestions} onInputChange={handleInputChange} onSelect={setSelected} />
      <p className="mt-3">
        Selected:{" "}
        {selected ? \`\${selected.fullName} (\${selected.email})\` : "none"}
      </p>
    </>;
}`,...v.parameters?.docs?.source}}},y.parameters={...y.parameters,docs:{...y.parameters?.docs,source:{originalSource:`({
  allUsers = usersFixtures.threeUsers,
  ...args
}) => {
  const [suggestions, setSuggestions] = useState([]);
  const [selected, setSelected] = useState(null);
  const handleInputChange = text => {
    const needle = text.toLowerCase();
    setSuggestions(allUsers.filter(u => u.fullName.toLowerCase().includes(needle) || u.email.toLowerCase().includes(needle)));
  };
  return <>
      <UserTypeahead {...args} suggestions={suggestions} onInputChange={handleInputChange} onSelect={setSelected} />
      <p className="mt-3">
        Selected:{" "}
        {selected ? \`\${selected.fullName} (\${selected.email})\` : "none"}
      </p>
    </>;
}`,...y.parameters?.docs?.source}}},b.parameters={...b.parameters,docs:{...b.parameters?.docs,source:{originalSource:`args => <UserTypeahead {...args} suggestions={[]} isLoading={true} onInputChange={() => {}} onSelect={() => {}} />`,...b.parameters?.docs?.source}}},S.parameters={...S.parameters,docs:{...S.parameters?.docs,source:{originalSource:`({
  allUsers = usersFixtures.threeUsers,
  ...args
}) => {
  const [suggestions, setSuggestions] = useState([]);
  const [selected, setSelected] = useState(null);
  const handleInputChange = text => {
    const needle = text.toLowerCase();
    setSuggestions(allUsers.filter(u => u.fullName.toLowerCase().includes(needle) || u.email.toLowerCase().includes(needle)));
  };
  return <>
      <UserTypeahead {...args} suggestions={suggestions} onInputChange={handleInputChange} onSelect={setSelected} />
      <p className="mt-3">
        Selected:{" "}
        {selected ? \`\${selected.fullName} (\${selected.email})\` : "none"}
      </p>
    </>;
}`,...S.parameters?.docs?.source}}}})))()}w();export{h as Default,b as Loading,y as NoMatches,S as TooManyMatches,v as Try_Chris_Gaucho,C as __namedExportsOrder,p as default};