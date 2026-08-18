import { ErpMultiSelectComponent } from './erp-multi-select.component';

describe('ErpMultiSelectComponent',()=>{
 it('emits multiple selections without discarding previous values',()=>{const component=new ErpMultiSelectComponent();component.options=[{value:'A',label:'A'},{value:'B',label:'B'}];component.selected=['A'];spyOn(component.selectedChange,'emit');component.toggle('B');expect(component.selectedChange.emit).toHaveBeenCalledWith(['A','B']);});
 it('can select all and clear',()=>{const component=new ErpMultiSelectComponent();component.options=[{value:'A',label:'A'},{value:'B',label:'B'}];spyOn(component.selectedChange,'emit');component.selectAll();component.clear();expect(component.selectedChange.emit).toHaveBeenCalledWith(['A','B']);expect(component.selectedChange.emit).toHaveBeenCalledWith([]);});
});
